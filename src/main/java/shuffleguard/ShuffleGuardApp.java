package shuffleguard;

import shuffleguard.core.Tokenizer;
import shuffleguard.realtime.SqliteShuffleGuard;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ShuffleGuardApp {
    private static final Color WHITE=new Color(255,255,255);
    private static final Color BORDER=new Color(220,224,229);
    private static final Color BLUE=new Color(37,99,235);
    private static final Color[] MATCH_COLORS={new Color(204,226,255),new Color(255,225,184),new Color(204,239,218),new Color(230,214,255),new Color(255,211,221)};
    private final CompareFilesService comparer=new CompareFilesService();
    private final DefaultListModel<Path> compareFilesModel=new DefaultListModel<>();
    private final JList<Path> compareFiles=new JList<>(compareFilesModel);
    private final DefaultTableModel compareTableModel=new DefaultTableModel(
            new Object[]{"File A", "File B", "Plain LCS", "Fingerprint overlap", "ShuffleGuard"},0){
        @Override public boolean isCellEditable(int row,int column){return false;}
    };
    private final JTable compareTable=new JTable(compareTableModel);
    private final List<CompareFilesService.Result> comparisonRows=new ArrayList<>();
    private final DefaultListModel<SqliteShuffleGuard.StoredDocument> databaseModel=new DefaultListModel<>();
    private final JList<SqliteShuffleGuard.StoredDocument> databaseList=new JList<>(databaseModel);
    private final DefaultListModel<StoredMatch> resultModel=new DefaultListModel<>();
    private final JList<StoredMatch> resultList=new JList<>(resultModel);
    private final JLabel compareStatus=new JLabel("Choose two or more files to compare.");
    private final JLabel checkStatus=new JLabel("Choose a file to check against the saved database.");
    private Path queryPath;
    private String queryRaw;
    private SqliteShuffleGuard index;
    private JFrame frame;

    private record StoredMatch(SqliteShuffleGuard.StoredDocument document,SqliteShuffleGuard.Match match) { }

    public static void open(){
        try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){}
        UIManager.put("Panel.background",WHITE);UIManager.put("TabbedPane.background",WHITE);
        UIManager.put("Table.background",WHITE);UIManager.put("List.background",WHITE);
        UIManager.put("TextArea.background",WHITE);UIManager.put("TextPane.background",WHITE);
        UIManager.put("Table.selectionBackground",new Color(225,238,255));
        SwingUtilities.invokeLater(()->{
            try{new ShuffleGuardApp().show();}catch(Exception e){JOptionPane.showMessageDialog(null,e.getMessage(),"ShuffleGuard",JOptionPane.ERROR_MESSAGE);}
        });
    }

    private ShuffleGuardApp()throws Exception{
        Path db=Path.of("target","phase9b-demo-index.sqlite");
        index=new SqliteShuffleGuard(db);refreshDatabaseList();
    }

    private void show(){
        frame=new JFrame("ShuffleGuard — File Comparison");frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000,680));frame.setSize(1220,790);frame.setLayout(new BorderLayout());
        JTabbedPane tabs=new JTabbedPane();tabs.setBackground(WHITE);tabs.addTab("Compare Files",compareTab());tabs.addTab("Check a New File",checkTab());
        frame.add(tabs,BorderLayout.CENTER);
        frame.addWindowListener(new java.awt.event.WindowAdapter(){@Override public void windowClosing(java.awt.event.WindowEvent e){close();}});
        frame.setLocationRelativeTo(null);frame.setVisible(true);
    }

    private JPanel compareTab(){
        JPanel root=new JPanel(new BorderLayout(12,12));root.setBackground(WHITE);root.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        compareFiles.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);compareFiles.setCellRenderer(new PathRenderer());
        JPanel filePanel=section("Files",new JScrollPane(compareFiles));filePanel.setPreferredSize(new Dimension(260,400));
        JPanel fileButtons=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));fileButtons.setBackground(WHITE);
        JButton add=button("Add files",false),remove=button("Remove",false);fileButtons.add(add);fileButtons.add(remove);
        JPanel left=new JPanel(new BorderLayout(4,6));left.setBackground(WHITE);left.add(filePanel,BorderLayout.CENTER);left.add(fileButtons,BorderLayout.SOUTH);
        compareTable.setFillsViewportHeight(true);compareTable.setRowHeight(26);compareTable.setAutoCreateRowSorter(true);
        compareTable.getTableHeader().setBackground(WHITE);compareTable.getTableHeader().setFont(systemFont(Font.BOLD));
        JPanel results=section("Pair scores (first file is the source for asymmetric scores)",new JScrollPane(compareTable));
        JButton compare=button("Compare",true);JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));controls.setBackground(WHITE);controls.add(compare);controls.add(compareStatus);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,results);split.setResizeWeight(.23);split.setBorder(null);
        root.add(split,BorderLayout.CENTER);root.add(controls,BorderLayout.SOUTH);
        add.addActionListener(e->chooseCompareFiles());remove.addActionListener(e->{for(Path p:compareFiles.getSelectedValuesList())compareFilesModel.removeElement(p);});
        compare.addActionListener(e->compareSelected(compare));
        compareTable.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)openTablePair();}});
        return root;
    }

    private JPanel checkTab(){
        JPanel root=new JPanel(new BorderLayout(12,12));root.setBackground(WHITE);root.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        databaseList.setCellRenderer(new StoredDocumentRenderer());databaseList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel saved=section("Saved database files",new JScrollPane(databaseList));saved.setPreferredSize(new Dimension(310,400));
        JButton add=button("Add",false),remove=button("Remove",false);JPanel fileButtons=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));fileButtons.setBackground(WHITE);fileButtons.add(add);fileButtons.add(remove);
        JPanel left=new JPanel(new BorderLayout(4,6));left.setBackground(WHITE);left.add(saved,BorderLayout.CENTER);left.add(fileButtons,BorderLayout.SOUTH);
        resultList.setCellRenderer(new MatchRenderer());resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel resultPanel=section("Top matches",new JScrollPane(resultList));
        JPanel queryControls=new JPanel(new FlowLayout(FlowLayout.LEFT,8,6));queryControls.setBackground(WHITE);
        JButton pick=button("Choose file…",false),check=button("Check",true);JLabel selected=new JLabel("No file selected");
        pick.addActionListener(e->chooseQuery(selected));check.addActionListener(e->checkQuery(check));
        add.addActionListener(e->addDatabaseFiles(add));remove.addActionListener(e->removeDatabaseFiles());
        queryControls.add(pick);queryControls.add(selected);queryControls.add(check);queryControls.add(checkStatus);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,resultPanel);split.setResizeWeight(.28);split.setBorder(null);
        root.add(split,BorderLayout.CENTER);root.add(queryControls,BorderLayout.SOUTH);
        resultList.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)openCheckPair();}});
        return root;
    }

    private void chooseCompareFiles(){
        JFileChooser chooser=new JFileChooser();chooser.setMultiSelectionEnabled(true);chooser.setDialogTitle("Choose two or more files");
        if(chooser.showOpenDialog(frame)!=JFileChooser.APPROVE_OPTION)return;
        for(java.io.File file:chooser.getSelectedFiles()){Path path=file.toPath().toAbsolutePath().normalize();if(!contains(compareFilesModel,path))compareFilesModel.addElement(path);}
        compareStatus.setText(compareFilesModel.size()+" files selected.");
    }

    private void compareSelected(JButton button){
        if(compareFilesModel.size()<2){message("Select at least two files.");return;}
        List<Path> files=new ArrayList<>();for(int i=0;i<compareFilesModel.size();i++)files.add(compareFilesModel.get(i));
        boolean code=CompareFilesService.mode(files.get(0))==Tokenizer.Mode.CODE;
        if(files.stream().anyMatch(path->(CompareFilesService.mode(path)==Tokenizer.Mode.CODE)!=code)){message("Choose either text files or Java files for one comparison run.");return;}
        button.setEnabled(false);compareStatus.setText("Comparing "+files.size()+" files…");
        new SwingWorker<List<CompareFilesService.Result>,Void>(){
            @Override protected List<CompareFilesService.Result> doInBackground()throws Exception{
                List<CompareFilesService.Result> rows=new ArrayList<>();
                for(int i=0;i<files.size();i++)for(int j=i+1;j<files.size();j++)rows.add(comparer.compare(files.get(i),files.get(j)));
                return rows;
            }
            @Override protected void done(){
                try{comparisonRows.clear();comparisonRows.addAll(get());renderComparisonTable();compareStatus.setText("Compared "+files.size()+" files; "+comparisonRows.size()+" pairs.");}
                catch(Exception ex){message(rootMessage(ex));compareStatus.setText("Comparison failed.");}
                finally{button.setEnabled(true);}
            }
        }.execute();
    }

    private void renderComparisonTable(){
        compareTableModel.setRowCount(0);
        for(CompareFilesService.Result r:comparisonRows)compareTableModel.addRow(new Object[]{
                r.first().getFileName().toString(),r.second().getFileName().toString(),percent(r.plainLcs()),
                percent(r.fingerprintOverlap()),percent(r.shuffleGuard())});
    }

    private void openTablePair(){
        int view=compareTable.getSelectedRow();if(view<0)return;int row=compareTable.convertRowIndexToModel(view);
        if(row>=0&&row<comparisonRows.size())openDetail(comparisonRows.get(row));
    }

    private void addDatabaseFiles(JButton button){
        JFileChooser chooser=new JFileChooser();chooser.setMultiSelectionEnabled(true);chooser.setDialogTitle("Add files to saved database");
        if(chooser.showOpenDialog(frame)!=JFileChooser.APPROVE_OPTION)return;
        List<Path> paths=java.util.Arrays.stream(chooser.getSelectedFiles()).map(java.io.File::toPath).toList();button.setEnabled(false);checkStatus.setText("Adding files…");
        new SwingWorker<Integer,Void>(){
            @Override protected Integer doInBackground()throws Exception{
                int added=0;
                for(Path path:paths){Path normalized=path.toAbsolutePath().normalize();String id=normalized.toString();
                    if(index.storedDocuments().stream().anyMatch(d->d.id().equals(id)))continue;
                    String mode=CompareFilesService.mode(normalized)==Tokenizer.Mode.CODE?"code":"text";
                    index.ingest(id,normalized.toString(),mode,Files.readString(normalized,StandardCharsets.UTF_8));added++;
                }
                return added;
            }
            @Override protected void done(){try{int count=get();refreshDatabaseList();checkStatus.setText("Added "+count+" files.");}catch(Exception ex){message(rootMessage(ex));checkStatus.setText("Add failed.");}finally{button.setEnabled(true);}}
        }.execute();
    }

    private void removeDatabaseFiles(){
        List<SqliteShuffleGuard.StoredDocument> selected=databaseList.getSelectedValuesList();if(selected.isEmpty())return;
        try{for(SqliteShuffleGuard.StoredDocument doc:selected)index.delete(doc.id());refreshDatabaseList();checkStatus.setText("Removed "+selected.size()+" files.");}
        catch(Exception ex){message(rootMessage(ex));}
    }

    private void chooseQuery(JLabel label){
        JFileChooser chooser=new JFileChooser();chooser.setMultiSelectionEnabled(false);chooser.setDialogTitle("Choose a file to check");
        if(chooser.showOpenDialog(frame)!=JFileChooser.APPROVE_OPTION)return;
        queryPath=chooser.getSelectedFile().toPath().toAbsolutePath().normalize();label.setText(queryPath.getFileName().toString());
    }

    private void checkQuery(JButton button){
        if(queryPath==null){message("Choose a file first.");return;}
        Path selected=queryPath;button.setEnabled(false);checkStatus.setText("Checking…");
        new SwingWorker<List<StoredMatch>,Void>(){
            private long elapsed;private int against;
            @Override protected List<StoredMatch> doInBackground()throws Exception{
                long start=System.nanoTime();String raw=Files.readString(selected,StandardCharsets.UTF_8);
                String mode=CompareFilesService.mode(selected)==Tokenizer.Mode.CODE?"code":"text";
                against=(int)index.storedDocuments().stream().filter(doc->doc.mode().equals(mode)).count();
                SqliteShuffleGuard.CheckResult checked=index.check(mode,raw);queryRaw=raw;elapsed=System.nanoTime()-start;
                Map<String,SqliteShuffleGuard.StoredDocument> docs=new HashMap<>();for(var d:index.storedDocuments())docs.put(d.id(),d);
                List<StoredMatch> matches=new ArrayList<>();for(var match:checked.matches()){var doc=docs.get(match.docId());if(doc!=null)matches.add(new StoredMatch(doc,match));}
                return matches;
            }
            @Override protected void done(){
                try{resultModel.clear();for(StoredMatch match:get())resultModel.addElement(match);
                    checkStatus.setText(String.format(Locale.ROOT,"Checked against %d files in %.2f s",against,elapsed/1e9));}
                catch(Exception ex){message(rootMessage(ex));checkStatus.setText("Check failed.");}
                finally{button.setEnabled(true);}
            }
        }.execute();
    }

    private void openCheckPair(){
        StoredMatch selected=resultList.getSelectedValue();if(selected==null||queryPath==null||queryRaw==null)return;
        try{openDetail(comparer.compare(Path.of(selected.document().source()),queryPath));}
        catch(Exception ex){message(rootMessage(ex));}
    }

    private void openDetail(CompareFilesService.Result result){
        try{
            String rawA=Files.readString(result.first(),StandardCharsets.UTF_8),rawB=Files.readString(result.second(),StandardCharsets.UTF_8);
            JDialog dialog=new JDialog(frame,"Matched spans — "+result.first().getFileName()+" / "+result.second().getFileName(),false);
            dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);dialog.setLayout(new BorderLayout(8,8));
            JPanel headings=new JPanel(new GridLayout(1,2,8,0));headings.setBackground(WHITE);headings.add(new JLabel(result.first().toString()));headings.add(new JLabel(result.second().toString()));
            JTextPane left=textPane(rawA),right=textPane(rawB);applyHighlights(left,right,result.spans());
            JSplitPane panes=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,new JScrollPane(left),new JScrollPane(right));panes.setResizeWeight(.5);panes.setBorder(null);
            JPanel bottom=new JPanel(new BorderLayout(4,4));bottom.setBackground(WHITE);bottom.add(matchLegend(result.spans()),BorderLayout.NORTH);
            bottom.add(new JLabel("Shuffle report: Kendall-tau distance "+result.shuffleReport().kendallTau()+"; crossings "+result.shuffleReport().crossings()+"; permutation "+result.shuffleReport().permutation()),BorderLayout.SOUTH);
            dialog.add(headings,BorderLayout.NORTH);dialog.add(panes,BorderLayout.CENTER);dialog.add(bottom,BorderLayout.SOUTH);
            dialog.setSize(1180,760);dialog.setLocationRelativeTo(frame);dialog.setVisible(true);
        }catch(IOException ex){message(ex.getMessage());}
    }

    private JTextPane textPane(String raw){JTextPane pane=new JTextPane();pane.setText(raw);pane.setEditable(false);pane.setFont(systemFont(Font.PLAIN));pane.setBackground(WHITE);pane.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));pane.setToolTipText("Highlights are exact LCS token positions after the configured normalization.");return pane;}

    private void applyHighlights(JTextPane left,JTextPane right,List<CompareFilesService.MatchSpan> spans){
        Highlighter.HighlightPainter[] painters=new Highlighter.HighlightPainter[MATCH_COLORS.length];
        for(int i=0;i<painters.length;i++)painters[i]=new DefaultHighlighter.DefaultHighlightPainter(MATCH_COLORS[i]);
        for(var span:spans){Highlighter.HighlightPainter painter=painters[(span.number()-1)%painters.length];
            try{left.getHighlighter().addHighlight(span.firstStart(),span.firstEnd(),painter);right.getHighlighter().addHighlight(span.secondStart(),span.secondEnd(),painter);}catch(javax.swing.text.BadLocationException ignored){}
        }
    }

    private JPanel matchLegend(List<CompareFilesService.MatchSpan> spans){
        JPanel legend=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));legend.setBackground(WHITE);
        int count=spans.stream().mapToInt(CompareFilesService.MatchSpan::number).max().orElse(0);
        if(count==0)legend.add(new JLabel("No exact normalized token spans were matched."));
        for(int i=1;i<=count;i++){JLabel item=new JLabel(" Match "+i+" ");item.setOpaque(true);item.setBackground(MATCH_COLORS[(i-1)%MATCH_COLORS.length]);legend.add(item);}
        return legend;
    }

    private void refreshDatabaseList(){
        try{List<SqliteShuffleGuard.StoredDocument> docs=index.storedDocuments().stream().sorted(Comparator.comparing(SqliteShuffleGuard.StoredDocument::source,String.CASE_INSENSITIVE_ORDER)).toList();databaseModel.clear();for(var doc:docs)databaseModel.addElement(doc);}
        catch(Exception ex){message(rootMessage(ex));}
    }

    private JPanel section(String title,Component content){
        JPanel panel=new JPanel(new BorderLayout(4,4));panel.setBackground(WHITE);panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDER),title));panel.add(content,BorderLayout.CENTER);return panel;
    }

    private JButton button(String text,boolean primary){
        JButton button=new JButton(text);button.setFont(systemFont(Font.PLAIN));button.setFocusPainted(false);button.setOpaque(true);
        button.setBackground(primary?BLUE:WHITE);button.setForeground(primary?WHITE:Color.DARK_GRAY);
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?BLUE:BORDER),BorderFactory.createEmptyBorder(6,12,6,12)));
        return button;
    }

    private Font systemFont(int style){Font base=UIManager.getFont("Label.font");return new Font(base==null?Font.SANS_SERIF:base.getFamily(),style,base==null?13:base.getSize());}
    private String percent(double score){return String.format(Locale.ROOT,"%.1f%%",score*100.0);}
    private boolean contains(DefaultListModel<Path> model,Path path){for(int i=0;i<model.size();i++)if(model.get(i).equals(path))return true;return false;}
    private void message(String text){JOptionPane.showMessageDialog(frame,text,"ShuffleGuard",JOptionPane.INFORMATION_MESSAGE);}
    private String rootMessage(Exception e){Throwable root=e;while(root.getCause()!=null)root=root.getCause();return root.getMessage()==null?root.toString():root.getMessage();}
    private void close(){try{if(index!=null)index.close();}catch(Exception ignored){}frame.dispose();}

    private static final Border CELL_BORDER=BorderFactory.createEmptyBorder(5,6,5,6);
    private static final class PathRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);setText(((Path)value).getFileName().toString());setBorder(CELL_BORDER);return this;}
    }
    private static final class StoredDocumentRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);var doc=(SqliteShuffleGuard.StoredDocument)value;setText(Path.of(doc.source()).getFileName()+"  ·  "+doc.mode());setBorder(CELL_BORDER);setToolTipText(doc.source());return this;}
    }
    private static final class MatchRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);var match=(StoredMatch)value;setText(String.format(Locale.ROOT,"%.1f%%  —  %s",match.match().score()*100,Path.of(match.document().source()).getFileName()));setBorder(CELL_BORDER);setToolTipText(match.document().source());return this;}
    }
}
