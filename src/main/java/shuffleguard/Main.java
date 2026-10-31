package shuffleguard;

import shuffleguard.realtime.SqliteShuffleGuard;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("--demo")) {
            ShuffleGuardApp.open();
            return;
        }
        if (args[0].equals("--help")) {
            System.out.println("ShuffleGuard demo: java -jar shuffleguard.jar --demo");
            System.out.println("java -jar shuffleguard.jar ingest --db index.sqlite --id doc1 --mode text --file input.txt");
            System.out.println("java -jar shuffleguard.jar check --db index.sqlite --mode text --file query.txt [--top-c C]");
            System.out.println("java -jar shuffleguard.jar delete --db index.sqlite --id doc1");
            System.out.println("java -jar shuffleguard.jar rebuild --db index.sqlite");
            System.out.println("check defaults C to the number of indexed documents.");
            return;
        }
        try { run(args); }
        catch (Exception e) { System.err.println("ShuffleGuard error: " + e.getMessage()); System.exit(2); }
    }

    private static void run(String[] args) throws Exception {
        String command=args[0];Map<String,String> options=new HashMap<>();
        for(int i=1;i<args.length;i++){
            String key=args[i];if(!key.startsWith("--")||i+1>=args.length)throw new IllegalArgumentException("expected --option value");
            options.put(key.substring(2),args[++i]);
        }
        Path db=Path.of(required(options,"db"));
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            switch(command){
                case "ingest"->{
                    String id=required(options,"id"),mode=required(options,"mode");Path file=Path.of(required(options,"file"));
                    index.ingest(id,file.toString(),mode,Files.readString(file,StandardCharsets.UTF_8));
                    System.out.println("ingested "+id+"; database documents="+index.documentCount());
                }
                case "check"->{
                    String mode=required(options,"mode");Path file=Path.of(required(options,"file"));
                    int c=Integer.parseInt(options.getOrDefault("top-c",Integer.toString(Math.max(1,index.documentCount()))));
                    SqliteShuffleGuard.CheckResult result=index.check(mode,Files.readString(file,StandardCharsets.UTF_8),c);
                    System.out.println("top-C="+c+" database-documents="+index.documentCount());
                    System.out.printf(java.util.Locale.ROOT,"L1 %.3f ms; L2+L3 %.3f ms; candidates=%d%n",result.timings().l1Nanos()/1e6,result.timings().l2l3Nanos()/1e6,result.timings().candidates());
                    for(SqliteShuffleGuard.Match match:result.matches())System.out.printf(java.util.Locale.ROOT,"%s score=%.6f shared=%d%n",match.docId(),match.score(),match.sharedFingerprints());
                }
                case "delete"->{System.out.println(index.delete(required(options,"id"))?"deleted":"not found");}
                case "rebuild"->{index.rebuild();System.out.println("rebuilt; database documents="+index.documentCount());}
                default->throw new IllegalArgumentException("unknown command: "+command);
            }
        }
    }

    private static String required(Map<String,String> options,String name){
        String value=options.get(name);if(value==null||value.isBlank())throw new IllegalArgumentException("missing --"+name);return value;
    }
}
