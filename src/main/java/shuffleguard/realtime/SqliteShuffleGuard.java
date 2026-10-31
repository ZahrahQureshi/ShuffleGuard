package shuffleguard.realtime;

import shuffleguard.core.*;
import shuffleguard.hashing.Normalizer;
import shuffleguard.hashing.NormalizationOptions;
import shuffleguard.l1.Candidate;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/** SQLite-backed L1 postings and cached CDC block fingerprints. */
public final class SqliteShuffleGuard implements AutoCloseable {
    private static final long MODULUS = 1_000_000_007L;
    private static final long SEED = 9009L;
    private static final double TAU2 = .10;
    private final Path databasePath;
    private final Connection connection;
    private final Winnower l1 = new Winnower(10, 8, MODULUS, 1000L);
    private final Winnower l2 = new Winnower(5, 4, MODULUS, SEED);
    private final Map<String, ContentDefinedChunker> chunkers = new HashMap<>();
    private final Map<String, Indexed> documents = new LinkedHashMap<>();
    private final Map<String, Set<String>> persistedTokens = new HashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Normalizer normalizer = new Normalizer();

    private record Indexed(String id, String source, String mode, List<String> tokens,
                           List<Block> blocks, Map<Integer, Set<Long>> fingerprints) { }
    private record Saved(String id,String source,String mode,List<String> tokens) { }
    public record Match(String docId, int sharedFingerprints, double score) { }
    public record StoredDocument(String id,String source,String mode) { }
    public record Timings(long l1Nanos, long l2l3Nanos, int candidates) { }
    public record ScanResult(long elapsedNanos,int documentsScored,long lcsChecksum) { }
    public record CheckResult(List<Match> matches, Timings timings) {
        public CheckResult { matches = List.copyOf(matches); }
    }

    public SqliteShuffleGuard(Path database) throws SQLException, IOException {
        Path absolute = database.toAbsolutePath();
        if (absolute.getParent() != null) Files.createDirectories(absolute.getParent());
        databasePath=absolute;
        connection = DriverManager.getConnection("jdbc:sqlite:" + absolute);
        try(Statement s=connection.createStatement()){
            s.execute("PRAGMA journal_mode=WAL");
            s.execute("PRAGMA synchronous=NORMAL");
        }
        createSchema();
        loadDictionaries();
        loadDocuments();
    }

    public int documentCount() {
        lock.readLock().lock();
        try { return documents.size(); }
        finally { lock.readLock().unlock(); }
    }

    public List<StoredDocument> storedDocuments(){
        lock.readLock().lock();
        try{return documents.values().stream().map(d->new StoredDocument(d.id(),d.source(),d.mode())).toList();}
        finally{lock.readLock().unlock();}
    }

    public void ingest(String id, String source, String mode, String raw) throws SQLException, IOException {
        Tokenizer.Mode tokenizerMode = parseMode(mode);
        List<String> tokens = normalizer.normalize(raw, tokenizerMode, NormalizationOptions.standard());
        ingestTokens(id, source, mode.toLowerCase(Locale.ROOT), tokens);
    }

    public void ingestTokens(String id, String source, String mode, List<String> tokens)
            throws SQLException, IOException {
        lock.writeLock().lock();
        try {
            if (documents.containsKey(id)) throw new IllegalArgumentException("duplicate document id: " + id);
            String normalizedMode = mode.toLowerCase(Locale.ROOT);
            if (!normalizedMode.equals("text") && !normalizedMode.equals("code"))
                throw new IllegalArgumentException("mode must be text or code");
            List<String> stableTokens = List.copyOf(tokens);
            Map<Long, Integer> counts = l1.counts(stableTokens);
            ContentDefinedChunker chunker = chunker(normalizedMode);
            List<Block> blocks = chunker.chunk(new Document(id, source, stableTokens));
            BlockFingerprints blockFingerprints = new BlockFingerprints(l2);
            Map<Integer, Set<Long>> fps = blockFingerprints.fingerprints(blocks);
            byte[] encodedTokens = encodeTokens(stableTokens);

            connection.setAutoCommit(false);
            try {
                try (PreparedStatement doc = connection.prepareStatement(
                        "INSERT INTO documents(doc_id,source,mode,tokens) VALUES(?,?,?,?)")) {
                    doc.setString(1,id); doc.setString(2,source); doc.setString(3,normalizedMode); doc.setBytes(4,encodedTokens); doc.executeUpdate();
                }
                try (PreparedStatement post = connection.prepareStatement(
                        "INSERT INTO postings(fingerprint,doc_id,count) VALUES(?,?,?)")) {
                    for (var entry : counts.entrySet()) {
                        post.setLong(1,entry.getKey()); post.setString(2,id); post.setInt(3,entry.getValue()); post.addBatch();
                    }
                    post.executeBatch();
                }
                saveBlocks(id, blocks, fps);
                saveEncoder("l1",l1.tokenIds(),stableTokens);
                saveEncoder("l2",l2.tokenIds(),stableTokens);
                saveEncoder("cdc:"+normalizedMode,chunker.tokenIds(),stableTokens);
                connection.commit();
                rememberEncoder("l1",l1.tokenIds(),stableTokens);
                rememberEncoder("l2",l2.tokenIds(),stableTokens);
                rememberEncoder("cdc:"+normalizedMode,chunker.tokenIds(),stableTokens);
            } catch (SQLException e) {
                connection.rollback(); throw e;
            } finally { connection.setAutoCommit(true); }
            documents.put(id,new Indexed(id,source,normalizedMode,stableTokens,blocks,fps));
        } finally { lock.writeLock().unlock(); }
    }

    public boolean delete(String id) throws SQLException {
        lock.writeLock().lock();
        try {
            try (PreparedStatement statement=connection.prepareStatement("DELETE FROM documents WHERE doc_id=?")) {
                statement.setString(1,id);
                if(statement.executeUpdate()==0)return false;
            }
            documents.remove(id);
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public void rebuild() throws SQLException {
        lock.writeLock().lock();
        try {
            connection.setAutoCommit(false);
            try (Statement statement=connection.createStatement()) {
                statement.executeUpdate("DELETE FROM postings");
                statement.executeUpdate("DELETE FROM block_fingerprints");
                statement.executeUpdate("DELETE FROM doc_blocks");
                connection.commit();
            } catch (SQLException e) { connection.rollback(); throw e; }
            finally { connection.setAutoCommit(true); }
            Map<String,Indexed> rebuilt=new LinkedHashMap<>();
            for (Indexed old : documents.values()) {
                Map<Long,Integer> counts=l1.counts(old.tokens());
                ContentDefinedChunker chunker=chunker(old.mode());
                List<Block> blocks=chunker.chunk(new Document(old.id(),old.source(),old.tokens()));
                Map<Integer,Set<Long>> fps=new BlockFingerprints(l2).fingerprints(blocks);
                connection.setAutoCommit(false);
                try {
                    savePostings(old.id(),counts); saveBlocks(old.id(),blocks,fps);
                    connection.commit();
                } catch(SQLException e){connection.rollback();throw e;}
                finally{connection.setAutoCommit(true);}
                rebuilt.put(old.id(),new Indexed(old.id(),old.source(),old.mode(),old.tokens(),blocks,fps));
            }
            documents.clear(); documents.putAll(rebuilt);
        } finally { lock.writeLock().unlock(); }
    }

    public CheckResult check(String mode, String raw) throws SQLException {
        return check(mode,raw,Math.max(1,documentCount()));
    }

    public CheckResult check(String mode,String raw,int topC)throws SQLException{
        Tokenizer.Mode tokenizerMode=parseMode(mode);
        List<String> tokens=normalizer.normalize(raw,tokenizerMode,NormalizationOptions.standard());
        return checkTokens(mode.toLowerCase(Locale.ROOT),tokens,topC);
    }

    public CheckResult checkTokens(String mode,List<String> tokens,int topC) throws SQLException {
        lock.readLock().lock();
        try {
            String normalizedMode=mode.toLowerCase(Locale.ROOT);
            if(topC<1)throw new IllegalArgumentException("C must be positive");
            long start=System.nanoTime();Map<Long,Integer> queryCounts=l1.counts(tokens);
            Map<String,Integer> shared=new HashMap<>();
            synchronized(connection){
                try(PreparedStatement statement=connection.prepareStatement("SELECT doc_id,count FROM postings WHERE fingerprint=?")){
                    for(var entry:queryCounts.entrySet()){
                        statement.setLong(1,entry.getKey());
                        try(ResultSet rows=statement.executeQuery()){
                            while(rows.next())shared.merge(rows.getString(1),Math.min(entry.getValue(),rows.getInt(2)),Integer::sum);
                        }
                    }
                }
            }
            List<Candidate> candidates=new ArrayList<>();
            for(var entry:shared.entrySet()){
                Indexed indexed=documents.get(entry.getKey());
                if(indexed!=null&&indexed.mode().equals(normalizedMode)&&entry.getValue()>=1)
                    candidates.add(new Candidate(entry.getKey(),entry.getValue()));
            }
            candidates.sort(Comparator.comparingInt(Candidate::sharedFingerprints).reversed().thenComparing(Candidate::docId));
            if(candidates.size()>topC)candidates=new ArrayList<>(candidates.subList(0,topC));
            long l1Nanos=System.nanoTime()-start;

            ContentDefinedChunker chunker=chunker(normalizedMode);
            List<Block> queryBlocks=chunker.chunk(new Document("query","query",tokens));
            Map<Integer,Set<Long>> queryFps=new BlockFingerprints(l2).fingerprints(queryBlocks);
            List<Match> matches=new ArrayList<>();GreedyMatcher matcher=new GreedyMatcher();
            for(Candidate candidate:candidates){
                Indexed indexed=documents.get(candidate.docId());if(indexed==null)continue;
                BlockMatchGraph graph=BlockMatchGraph.fromFingerprintSets(indexed.blocks(),queryBlocks,indexed.fingerprints(),queryFps,TAU2);
                MatchingResult matching=matcher.match(graph);
                double score=Level3Scorer.score(indexed.blocks(),queryBlocks,matching).verifiedCoverage();
                matches.add(new Match(candidate.docId(),candidate.sharedFingerprints(),score));
            }
            matches.sort(Comparator.comparingDouble(Match::score).reversed().thenComparing(Match::docId));
            return new CheckResult(matches,new Timings(l1Nanos,System.nanoTime()-start-l1Nanos,candidates.size()));
        } finally { lock.readLock().unlock(); }
    }

    public ScanResult scanAllPairsLcs(List<String> query){
        lock.readLock().lock();
        try{
            long start=System.nanoTime(),checksum=0;
            for(Indexed document:documents.values()){
                int[] row=new int[query.size()+1];
                for(String token:document.tokens()){
                    int diagonal=0;
                    for(int j=1;j<=query.size();j++){
                        int old=row[j];row[j]=token.equals(query.get(j-1))?diagonal+1:Math.max(row[j],row[j-1]);diagonal=old;
                    }
                }
                checksum+=row[query.size()];
            }
            return new ScanResult(System.nanoTime()-start,documents.size(),checksum);
        }finally{lock.readLock().unlock();}
    }

    public long indexBytes() throws IOException {
        long bytes=Files.exists(databasePath)?Files.size(databasePath):0;
        Path wal=Path.of(databasePath+"-wal"),shm=Path.of(databasePath+"-shm");
        if(Files.exists(wal))bytes+=Files.size(wal);if(Files.exists(shm))bytes+=Files.size(shm);
        return bytes;
    }

    private void createSchema() throws SQLException {
        try(Statement s=connection.createStatement()){
            s.executeUpdate("CREATE TABLE IF NOT EXISTS documents(doc_id TEXT PRIMARY KEY,source TEXT NOT NULL,mode TEXT NOT NULL,tokens BLOB NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS postings(fingerprint INTEGER NOT NULL,doc_id TEXT NOT NULL,count INTEGER NOT NULL,PRIMARY KEY(fingerprint,doc_id),FOREIGN KEY(doc_id) REFERENCES documents(doc_id) ON DELETE CASCADE)");
            s.executeUpdate("CREATE INDEX IF NOT EXISTS postings_by_doc ON postings(doc_id)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS token_ids(encoder TEXT NOT NULL,token TEXT NOT NULL,id INTEGER NOT NULL,PRIMARY KEY(encoder,token),UNIQUE(encoder,id))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS doc_blocks(doc_id TEXT NOT NULL,block_idx INTEGER NOT NULL,start_token INTEGER NOT NULL,end_token INTEGER NOT NULL,PRIMARY KEY(doc_id,block_idx),FOREIGN KEY(doc_id) REFERENCES documents(doc_id) ON DELETE CASCADE)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS block_fingerprints(doc_id TEXT NOT NULL,block_idx INTEGER NOT NULL,fingerprint INTEGER NOT NULL,PRIMARY KEY(doc_id,block_idx,fingerprint),FOREIGN KEY(doc_id,block_idx) REFERENCES doc_blocks(doc_id,block_idx) ON DELETE CASCADE)");
            s.executeUpdate("PRAGMA foreign_keys=ON");
        }
    }

    private void loadDictionaries() throws SQLException {
        try(Statement s=connection.createStatement();ResultSet rows=s.executeQuery("SELECT encoder,token,id FROM token_ids ORDER BY encoder,id")){
            while(rows.next()){
                String name=rows.getString(1),token=rows.getString(2);int id=rows.getInt(3);
                persistedTokens.computeIfAbsent(name,k->new HashSet<>()).add(token);
                if(name.equals("l1"))l1.registerTokenId(token,id);
                else if(name.equals("l2"))l2.registerTokenId(token,id);
                else if(name.startsWith("cdc:"))chunker(name.substring(4)).registerTokenId(token,id);
            }
        }
    }

    private void loadDocuments() throws SQLException, IOException {
        Map<String,Saved> saved=new LinkedHashMap<>();Map<String,List<Block>> blocks=new HashMap<>();
        Map<String,Map<Integer,Set<Long>>> fingerprints=new HashMap<>();
        try(Statement s=connection.createStatement();ResultSet rows=s.executeQuery("SELECT doc_id,source,mode,tokens FROM documents ORDER BY rowid")){
            while(rows.next()){
                String id=rows.getString(1),source=rows.getString(2),mode=rows.getString(3);
                List<String> tokens=decodeTokens(rows.getBytes(4));
                saved.put(id,new Saved(id,source,mode,tokens));blocks.put(id,new ArrayList<>());fingerprints.put(id,new HashMap<>());
            }
        }
        try(Statement s=connection.createStatement();ResultSet rows=s.executeQuery("SELECT doc_id,block_idx,start_token,end_token FROM doc_blocks ORDER BY doc_id,block_idx")){
            while(rows.next()){
                String id=rows.getString(1);Saved doc=saved.get(id);if(doc==null)continue;
                int idx=rows.getInt(2),start=rows.getInt(3),end=rows.getInt(4);
                blocks.get(id).add(new Block(id,idx,start,end,doc.tokens().subList(start,end+1)));
            }
        }
        try(Statement s=connection.createStatement();ResultSet rows=s.executeQuery("SELECT doc_id,block_idx,fingerprint FROM block_fingerprints ORDER BY doc_id,block_idx")){
            while(rows.next()){
                String id=rows.getString(1);if(!fingerprints.containsKey(id))continue;
                fingerprints.get(id).computeIfAbsent(rows.getInt(2),k->new HashSet<>()).add(rows.getLong(3));
            }
        }
        for(Saved doc:saved.values()){
            Map<Integer,Set<Long>> frozen=new HashMap<>();fingerprints.get(doc.id()).forEach((idx,set)->frozen.put(idx,Set.copyOf(set)));
            documents.put(doc.id(),new Indexed(doc.id(),doc.source(),doc.mode(),doc.tokens(),List.copyOf(blocks.get(doc.id())),Map.copyOf(frozen)));
        }
    }

    private void savePostings(String id,Map<Long,Integer> counts)throws SQLException{
        try(PreparedStatement p=connection.prepareStatement("INSERT INTO postings(fingerprint,doc_id,count) VALUES(?,?,?)")){
            for(var e:counts.entrySet()){p.setLong(1,e.getKey());p.setString(2,id);p.setInt(3,e.getValue());p.addBatch();}p.executeBatch();
        }
    }

    private void saveBlocks(String id,List<Block> blocks,Map<Integer,Set<Long>> fps)throws SQLException{
        try(PreparedStatement b=connection.prepareStatement("INSERT INTO doc_blocks(doc_id,block_idx,start_token,end_token) VALUES(?,?,?,?)");
            PreparedStatement f=connection.prepareStatement("INSERT INTO block_fingerprints(doc_id,block_idx,fingerprint) VALUES(?,?,?)")){
            for(Block block:blocks){b.setString(1,id);b.setInt(2,block.index());b.setInt(3,block.tokenStart());b.setInt(4,block.tokenEnd());b.addBatch();for(long fp:fps.getOrDefault(block.index(),Set.of())){f.setString(1,id);f.setInt(2,block.index());f.setLong(3,fp);f.addBatch();}}
            b.executeBatch();f.executeBatch();
        }
    }

    private void saveEncoder(String name,Map<String,Integer> entries,Collection<String> tokens)throws SQLException{
        Set<String> saved=persistedTokens.computeIfAbsent(name,k->new HashSet<>());
        try(PreparedStatement p=connection.prepareStatement("INSERT OR IGNORE INTO token_ids(encoder,token,id) VALUES(?,?,?)")){
            for(String token:new HashSet<>(tokens)){Integer id=entries.get(token);if(id!=null&&!saved.contains(token)){p.setString(1,name);p.setString(2,token);p.setInt(3,id);p.addBatch();}}p.executeBatch();
        }
    }

    private void rememberEncoder(String name,Map<String,Integer> entries,Collection<String> tokens){Set<String> saved=persistedTokens.computeIfAbsent(name,k->new HashSet<>());for(String token:tokens)if(entries.containsKey(token))saved.add(token);}

    private ContentDefinedChunker chunker(String mode){
        return chunkers.computeIfAbsent(mode,m->m.equals("code")
                ?new ContentDefinedChunker(3,8,64,64,MODULUS,SEED)
                :new ContentDefinedChunker(5,8,64,32,MODULUS,SEED));
    }

    private Tokenizer.Mode parseMode(String mode){return switch(mode.toLowerCase(Locale.ROOT)){
        case "text"->Tokenizer.Mode.TEXT;case "code"->Tokenizer.Mode.CODE;default->throw new IllegalArgumentException("mode must be text or code");};}

    private byte[] encodeTokens(List<String> tokens)throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(DataOutputStream out=new DataOutputStream(bytes)){out.writeInt(tokens.size());for(String token:tokens)out.writeUTF(token);}return bytes.toByteArray();
    }
    private List<String> decodeTokens(byte[] data)throws IOException{
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(data))){int size=in.readInt();List<String> out=new ArrayList<>(size);for(int i=0;i<size;i++)out.add(in.readUTF());return List.copyOf(out);}
    }

    @Override public void close()throws SQLException{connection.close();}
}
