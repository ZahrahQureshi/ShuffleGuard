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
    private static final Color CANVAS=new Color(243,246,251);
    private static final Color BORDER=new Color(220,227,237);
    private static final Color TEXT=new Color(35,45,62);
    private static final Color MUTED=new Color(103,116,137);
    private static final Color BLUE=new Color(55,103,197);
    private static final Color BLUE_PALE=new Color(235,242,254);
    private static final Color GREEN=new Color(38,139,98);
    private static final Color AMBER=new Color(183,123,30);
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
    private final List<PasteEntry> pasteEntries=new ArrayList<>();
    private final JPanel pasteInputs=new JPanel(new GridLayout(0,2,12,12));
    private final DefaultTableModel pasteTableModel=new DefaultTableModel(
            new Object[]{"Text A", "Text B", "Plain LCS", "Fingerprint overlap", "ShuffleGuard"},0){
        @Override public boolean isCellEditable(int row,int column){return false;}
    };
    private final JTable pasteTable=new JTable(pasteTableModel);
    private final List<CompareFilesService.Result> pasteRows=new ArrayList<>();
    private final JComboBox<String> pasteMode=new JComboBox<>(new String[]{"Text", "Java code"});
    private final JLabel pasteStatus=new JLabel("Paste at least a few sentences in each text area.");
    private JSplitPane pasteSplit;
    private JPanel pasteResultsPanel;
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
        // Swing uses logical points; the JVM applies Windows HiDPI scaling.
        Font regular=new Font("Segoe UI",Font.PLAIN,12);
        UIManager.put("Label.font",regular);UIManager.put("Button.font",regular);
        UIManager.put("TabbedPane.font",new Font("Segoe UI",Font.BOLD,13));
        UIManager.put("Table.font",new Font("Segoe UI",Font.PLAIN,12));
        UIManager.put("TableHeader.font",new Font("Segoe UI",Font.BOLD,12));
        UIManager.put("List.font",regular);UIManager.put("TextPane.font",regular);
        UIManager.put("Panel.background",CANVAS);UIManager.put("TabbedPane.background",CANVAS);
        UIManager.put("TabbedPane.foreground",TEXT);UIManager.put("Table.background",WHITE);
        UIManager.put("List.background",WHITE);UIManager.put("TextArea.background",WHITE);
        UIManager.put("TextPane.background",WHITE);UIManager.put("ScrollPane.background",WHITE);
        UIManager.put("Table.selectionBackground",BLUE_PALE);UIManager.put("Table.selectionForeground",TEXT);
        UIManager.put("List.selectionBackground",BLUE_PALE);UIManager.put("List.selectionForeground",TEXT);
        UIManager.put("TabbedPane.contentAreaColor",CANVAS);
        UIManager.put("TabbedPane.tabInsets",new Insets(6,12,6,12));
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
        frame.setMinimumSize(new Dimension(1080,700));frame.setSize(1360,860);frame.setLayout(new BorderLayout());
        JPanel shell=new JPanel(new BorderLayout(0,8));shell.setBackground(CANVAS);
        shell.setBorder(BorderFactory.createEmptyBorder(18,22,20,22));
        shell.add(appHeader(),BorderLayout.NORTH);
        JTabbedPane tabs=new JTabbedPane();tabs.setBackground(CANVAS);tabs.setFont(new Font("Segoe UI",Font.BOLD,13));
        tabs.addTab("Compare Files",compareTab());tabs.addTab("Check a New File",checkTab());tabs.addTab("Paste Text",pasteTab());
        shell.add(tabs,BorderLayout.CENTER);frame.add(shell,BorderLayout.CENTER);
        frame.addWindowListener(new java.awt.event.WindowAdapter(){@Override public void windowClosing(java.awt.event.WindowEvent e){close();}});
        frame.setLocationRelativeTo(null);frame.setExtendedState(JFrame.MAXIMIZED_BOTH);frame.setVisible(true);
    }

    private JPanel appHeader(){
        JPanel header=new JPanel(new BorderLayout(4,2));header.setBackground(CANVAS);
        JLabel title=new JLabel("ShuffleGuard");title.setFont(new Font("Segoe UI",Font.BOLD,20));title.setForeground(TEXT);
        JLabel subtitle=new JLabel("Compare files, inspect matched passages, and check documents against your saved index.");
        subtitle.setFont(new Font("Segoe UI",Font.PLAIN,12));subtitle.setForeground(MUTED);
        header.add(title,BorderLayout.NORTH);header.add(subtitle,BorderLayout.CENTER);
        header.setBorder(BorderFactory.createEmptyBorder(2,2,10,2));return header;
    }

    private JPanel compareTab(){
        JPanel root=new JPanel(new BorderLayout(12,12));root.setBackground(CANVAS);root.setBorder(BorderFactory.createEmptyBorder(12,2,8,2));
        compareFiles.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);compareFiles.setCellRenderer(new PathRenderer());
        compareFiles.setFont(systemFont(Font.PLAIN));compareFiles.setFixedCellHeight(32);
        JPanel filePanel=section("Files","Add two or more text files or Java files.",new JScrollPane(compareFiles));filePanel.setPreferredSize(new Dimension(320,500));
        JPanel fileButtons=new JPanel(new FlowLayout(FlowLayout.LEFT,8,6));fileButtons.setBackground(WHITE);
        JButton add=button("Add files",false),remove=button("Remove",false);fileButtons.add(add);fileButtons.add(remove);
        JPanel left=new JPanel(new BorderLayout(4,6));left.setBackground(WHITE);left.add(filePanel,BorderLayout.CENTER);left.add(fileButtons,BorderLayout.SOUTH);
        compareTable.setFillsViewportHeight(true);compareTable.setRowHeight(32);compareTable.setFont(systemFont(Font.PLAIN));
        compareTable.setAutoCreateRowSorter(true);compareTable.setShowVerticalLines(false);compareTable.setShowHorizontalLines(true);
        compareTable.setGridColor(BORDER);compareTable.setIntercellSpacing(new Dimension(0,1));
        compareTable.setSelectionBackground(BLUE_PALE);compareTable.setSelectionForeground(TEXT);
        compareTable.getTableHeader().setBackground(new Color(239,243,249));compareTable.getTableHeader().setForeground(MUTED);
        compareTable.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));compareTable.getTableHeader().setPreferredSize(new Dimension(0,34));
        compareTable.getColumnModel().getColumn(2).setCellRenderer(new ScoreRenderer(AMBER));
        compareTable.getColumnModel().getColumn(3).setCellRenderer(new ScoreRenderer(GREEN));
        compareTable.getColumnModel().getColumn(4).setCellRenderer(new ScoreRenderer(BLUE));
        JPanel results=section("Pair scores","Double-click any row to inspect matched spans and the shuffle report.",new JScrollPane(compareTable));
        JButton compare=button("Compare files",true);JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT,12,8));controls.setBackground(CANVAS);controls.add(compare);
        compareStatus.setFont(systemFont(Font.PLAIN));compareStatus.setForeground(MUTED);controls.add(compareStatus);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,results);split.setResizeWeight(.25);split.setDividerSize(8);split.setBorder(null);split.setBackground(CANVAS);
        root.add(split,BorderLayout.CENTER);root.add(controls,BorderLayout.SOUTH);
        add.addActionListener(e->chooseCompareFiles());remove.addActionListener(e->{for(Path p:compareFiles.getSelectedValuesList())compareFilesModel.removeElement(p);});
        compare.addActionListener(e->compareSelected(compare));
        compareTable.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)openTablePair();}});
        return root;
    }

    private JPanel pasteTab(){
        JPanel root=new JPanel(new BorderLayout(8,8));root.setBackground(CANVAS);root.setBorder(BorderFactory.createEmptyBorder(10,2,6,2));
        JPanel toolbar=new JPanel(new BorderLayout(8,0));toolbar.setBackground(CANVAS);
        JPanel modeControls=new JPanel(new FlowLayout(FlowLayout.LEFT,6,2));modeControls.setBackground(CANVAS);
        JLabel modeLabel=new JLabel("Compare as");modeLabel.setFont(new Font("Segoe UI",Font.PLAIN,12));modeLabel.setForeground(TEXT);
        pasteMode.setFont(systemFont(Font.PLAIN));pasteMode.setBackground(WHITE);pasteMode.setPreferredSize(new Dimension(130,32));
        modeControls.add(modeLabel);modeControls.add(pasteMode);
        JButton clear=button("Clear",false),compare=button("Compare",true);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,2));actions.setBackground(CANVAS);actions.add(clear);actions.add(compare);
        toolbar.add(modeControls,BorderLayout.WEST);toolbar.add(actions,BorderLayout.EAST);

        pasteInputs.setBackground(WHITE);pasteInputs.setBorder(BorderFactory.createEmptyBorder(2,2,2,2));
        if(pasteEntries.isEmpty()){addPasteEntry();addPasteEntry();}
        JButton add=linkButton("+ Add another text");
        JPanel inputPanel=new JPanel(new BorderLayout(4,4));inputPanel.setBackground(WHITE);
        inputPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),BorderFactory.createEmptyBorder(8,10,6,10)));
        inputPanel.add(pasteInputs,BorderLayout.CENTER);
        JPanel addRow=new JPanel(new FlowLayout(FlowLayout.LEFT,2,0));addRow.setBackground(WHITE);addRow.add(add);inputPanel.add(addRow,BorderLayout.SOUTH);

        styleScoreTable(pasteTable);
        pasteResultsPanel=section("Similarity results",new JScrollPane(pasteTable));pasteResultsPanel.setVisible(false);
        pasteSplit=new JSplitPane(JSplitPane.VERTICAL_SPLIT,inputPanel,pasteResultsPanel);pasteSplit.setResizeWeight(.60);pasteSplit.setDividerSize(7);pasteSplit.setBorder(null);pasteSplit.setBackground(CANVAS);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));footer.setBackground(CANVAS);pasteStatus.setFont(systemFont(Font.PLAIN));pasteStatus.setForeground(MUTED);footer.add(pasteStatus);
        root.add(toolbar,BorderLayout.NORTH);root.add(pasteSplit,BorderLayout.CENTER);root.add(footer,BorderLayout.SOUTH);
        add.addActionListener(e->addPasteEntry());clear.addActionListener(e->clearPastedTexts());compare.addActionListener(e->comparePastedTexts(compare));
        pasteTable.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)openPastePair();}});
        return root;
    }

    private void addPasteEntry(){
        int ordinal=pasteEntries.size();String label=ordinal<26?"Text "+(char)('A'+ordinal):"Text "+(ordinal+1);
        JPanel card=new JPanel(new BorderLayout(4,5));card.setBackground(WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(2,2,2,2));
        JLabel title=new JLabel(label);title.setFont(new Font("Segoe UI",Font.PLAIN,12));title.setForeground(MUTED);
        JTextArea area=new JTextArea(12,36);area.setFont(new Font("Segoe UI",Font.PLAIN,12));area.setForeground(TEXT);area.setBackground(WHITE);
        area.setLineWrap(true);area.setWrapStyleWord(true);area.setBorder(BorderFactory.createEmptyBorder(7,8,7,8));
        JScrollPane scroll=new JScrollPane(area);scroll.setBorder(BorderFactory.createLineBorder(BORDER));scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(title,BorderLayout.NORTH);card.add(scroll,BorderLayout.CENTER);card.setPreferredSize(new Dimension(440,260));
        pasteEntries.add(new PasteEntry(label,area));pasteInputs.add(card);pasteInputs.revalidate();pasteInputs.repaint();
    }

    private void clearPastedTexts(){
        pasteInputs.removeAll();pasteEntries.clear();pasteRows.clear();pasteTableModel.setRowCount(0);
        addPasteEntry();addPasteEntry();pasteMode.setSelectedIndex(0);pasteStatus.setText("Paste at least a few sentences in each text area.");
        pasteResultsPanel.setVisible(false);pasteSplit.revalidate();pasteSplit.repaint();
    }

    private void comparePastedTexts(JButton button){
        Tokenizer.Mode mode=pasteMode.getSelectedIndex()==1?Tokenizer.Mode.CODE:Tokenizer.Mode.TEXT;
        List<PasteEntry> entries=List.copyOf(pasteEntries);
        pasteTableModel.setRowCount(0);pasteRows.clear();
        pasteResultsPanel.setVisible(false);pasteSplit.revalidate();pasteSplit.repaint();
        if(entries.size()<2){message("Add at least two text areas.");return;}
        for(PasteEntry entry:entries){
            if(!comparer.hasFingerprints(entry.area().getText(),mode)){
                pasteStatus.setText("Paste at least a few sentences.");message("Paste at least a few sentences in each text area before comparing.");return;
            }
        }
        List<String> values=entries.stream().map(entry->entry.area().getText()).toList();
        button.setEnabled(false);pasteStatus.setText("Comparing pasted texts…");pasteTableModel.setRowCount(0);pasteRows.clear();
        new SwingWorker<List<CompareFilesService.Result>,Void>(){
            @Override protected List<CompareFilesService.Result> doInBackground(){
                List<CompareFilesService.Result> rows=new ArrayList<>();
                for(int i=0;i<entries.size();i++)for(int j=i+1;j<entries.size();j++)
                    rows.add(comparer.compareText(entries.get(i).name(),values.get(i),entries.get(j).name(),values.get(j),mode));
                return rows;
            }
            @Override protected void done(){
                try{pasteRows.addAll(get());for(var row:pasteRows)pasteTableModel.addRow(new Object[]{
                        row.first().getFileName().toString(),row.second().getFileName().toString(),percent(row.plainLcs()),
                        percent(row.fingerprintOverlap()),percent(row.shuffleGuard())});
                    pasteStatus.setText("Compared "+entries.size()+" texts; "+pasteRows.size()+" pairs.");
                    pasteResultsPanel.setVisible(true);pasteSplit.revalidate();pasteSplit.repaint();
                    SwingUtilities.invokeLater(()->pasteSplit.setDividerLocation(.60));}
                catch(Exception ex){message(rootMessage(ex));pasteStatus.setText("Comparison failed.");}
                finally{button.setEnabled(true);}
            }
        }.execute();
    }

    private void openPastePair(){
        int view=pasteTable.getSelectedRow();if(view<0)return;int row=pasteTable.convertRowIndexToModel(view);
        if(row>=0&&row<pasteRows.size())openDetail(pasteRows.get(row));
    }

    private void styleScoreTable(JTable table){
        table.setFillsViewportHeight(true);table.setRowHeight(30);table.setFont(systemFont(Font.PLAIN));
        table.setAutoCreateRowSorter(true);table.setShowVerticalLines(false);table.setShowHorizontalLines(true);table.setGridColor(BORDER);
        table.setIntercellSpacing(new Dimension(0,1));table.setSelectionBackground(BLUE_PALE);table.setSelectionForeground(TEXT);
        table.getTableHeader().setBackground(new Color(239,243,249));table.getTableHeader().setForeground(MUTED);
        table.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));table.getTableHeader().setPreferredSize(new Dimension(0,32));
        table.getColumnModel().getColumn(2).setCellRenderer(new ScoreRenderer(AMBER));
        table.getColumnModel().getColumn(3).setCellRenderer(new ScoreRenderer(GREEN));
        table.getColumnModel().getColumn(4).setCellRenderer(new ScoreRenderer(BLUE));
    }

    private record PasteEntry(String name,JTextArea area) { }

    private JButton linkButton(String text){
        JButton button=new JButton(text);button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI",Font.PLAIN,12));button.setForeground(BLUE);button.setBackground(WHITE);
        button.setOpaque(false);button.setContentAreaFilled(false);button.setBorderPainted(false);button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(3,4,3,4));button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return button;
    }

    private JPanel checkTab(){
        JPanel root=new JPanel(new BorderLayout(12,12));root.setBackground(CANVAS);root.setBorder(BorderFactory.createEmptyBorder(10,2,6,2));
        databaseList.setCellRenderer(new StoredDocumentRenderer());databaseList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);databaseList.setFixedCellHeight(34);
        JPanel saved=section("Saved database files","Add files here before checking a new document.",new JScrollPane(databaseList));saved.setPreferredSize(new Dimension(350,500));
        JButton add=button("Add files",false),remove=button("Remove",false);JPanel fileButtons=new JPanel(new FlowLayout(FlowLayout.LEFT,8,6));fileButtons.setBackground(WHITE);fileButtons.add(add);fileButtons.add(remove);
        JPanel left=new JPanel(new BorderLayout(4,6));left.setBackground(WHITE);left.add(saved,BorderLayout.CENTER);left.add(fileButtons,BorderLayout.SOUTH);
        resultList.setCellRenderer(new MatchRenderer());resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);resultList.setFixedCellHeight(36);
        JPanel resultPanel=section("Top matches","Double-click a result to view its matched passages.",new JScrollPane(resultList));
        JPanel queryControls=new JPanel(new FlowLayout(FlowLayout.LEFT,10,10));queryControls.setBackground(WHITE);
        queryControls.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),BorderFactory.createEmptyBorder(5,8,5,8)));
        JButton pick=button("Choose file…",false),check=button("Check file",true);JLabel selected=new JLabel("No file selected");selected.setForeground(MUTED);
        checkStatus.setFont(systemFont(Font.PLAIN));checkStatus.setForeground(MUTED);
        pick.addActionListener(e->chooseQuery(selected));check.addActionListener(e->checkQuery(check));
        add.addActionListener(e->addDatabaseFiles(add));remove.addActionListener(e->removeDatabaseFiles());
        queryControls.add(pick);queryControls.add(selected);queryControls.add(check);queryControls.add(checkStatus);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,resultPanel);split.setResizeWeight(.28);split.setDividerSize(8);split.setBorder(null);split.setBackground(CANVAS);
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
        String rawA=result.firstContent(),rawB=result.secondContent();
            JDialog dialog=new JDialog(frame,"Matched spans — "+result.first().getFileName()+" / "+result.second().getFileName(),false);
            dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);dialog.setLayout(new BorderLayout(12,12));dialog.getContentPane().setBackground(CANVAS);
            dialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
            JPanel headings=new JPanel(new GridLayout(1,2,12,0));headings.setBackground(CANVAS);
            headings.add(detailHeading("File A · source",result.first().toString()));headings.add(detailHeading("File B · compared",result.second().toString()));
            JTextPane left=textPane(rawA),right=textPane(rawB);applyHighlights(left,right,result.spans());
            JScrollPane leftScroll=new JScrollPane(left),rightScroll=new JScrollPane(right);styleDetailScroll(leftScroll);styleDetailScroll(rightScroll);
            JSplitPane panes=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,leftScroll,rightScroll);panes.setResizeWeight(.5);panes.setDividerSize(10);panes.setBorder(null);panes.setBackground(CANVAS);
            JPanel bottom=new JPanel(new BorderLayout(6,6));bottom.setBackground(WHITE);
            bottom.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),BorderFactory.createEmptyBorder(8,12,8,12)));
            JTextArea report=new JTextArea("Shuffle report: Kendall-tau distance "+result.shuffleReport().kendallTau()+"; crossings "+result.shuffleReport().crossings()+"; permutation "+result.shuffleReport().permutation());
            report.setFont(systemFont(Font.PLAIN));report.setForeground(TEXT);report.setBackground(WHITE);report.setEditable(false);report.setLineWrap(true);report.setWrapStyleWord(true);report.setFocusable(false);report.setRows(2);
            bottom.add(report,BorderLayout.NORTH);
            JScrollPane legendScroll=new JScrollPane(matchLegend(result.spans()),JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            legendScroll.setBorder(BorderFactory.createEmptyBorder());legendScroll.getViewport().setBackground(WHITE);
            bottom.add(legendScroll,BorderLayout.CENTER);
            dialog.add(headings,BorderLayout.NORTH);dialog.add(panes,BorderLayout.CENTER);dialog.add(bottom,BorderLayout.SOUTH);
            dialog.setMinimumSize(new Dimension(940,620));
            Rectangle usable=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int margin=16;dialog.setBounds(usable.x+margin,usable.y+margin,usable.width-margin*2,usable.height-margin*2);
            dialog.setVisible(true);
    }

    private JPanel detailHeading(String title,String path){
        JPanel panel=new JPanel(new BorderLayout(3,3));panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),BorderFactory.createEmptyBorder(9,12,9,12)));
        JLabel name=new JLabel(title);name.setFont(new Font("Segoe UI",Font.BOLD,12));name.setForeground(BLUE);
        JLabel file=new JLabel(path);file.setFont(systemFont(Font.PLAIN));file.setForeground(TEXT);
        panel.add(name,BorderLayout.NORTH);panel.add(file,BorderLayout.CENTER);return panel;
    }

    private void styleDetailScroll(JScrollPane scroll){scroll.setBorder(BorderFactory.createLineBorder(BORDER));scroll.getViewport().setBackground(WHITE);}

    private JTextPane textPane(String raw){JTextPane pane=new JTextPane();pane.setText(raw);pane.setEditable(false);pane.setFont(new Font("Segoe UI",Font.PLAIN,12));pane.setForeground(TEXT);pane.setBackground(WHITE);pane.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));pane.setToolTipText("Highlights are exact LCS token positions after the configured normalization.");return pane;}

    private void applyHighlights(JTextPane left,JTextPane right,List<CompareFilesService.MatchSpan> spans){
        Highlighter.HighlightPainter[] painters=new Highlighter.HighlightPainter[MATCH_COLORS.length];
        for(int i=0;i<painters.length;i++)painters[i]=new DefaultHighlighter.DefaultHighlightPainter(MATCH_COLORS[i]);
        for(var span:spans){Highlighter.HighlightPainter painter=painters[(span.number()-1)%painters.length];
            try{left.getHighlighter().addHighlight(span.firstStart(),span.firstEnd(),painter);right.getHighlighter().addHighlight(span.secondStart(),span.secondEnd(),painter);}catch(javax.swing.text.BadLocationException ignored){}
        }
    }

    private JPanel matchLegend(List<CompareFilesService.MatchSpan> spans){
        JPanel legend=new JPanel(new GridLayout(0,5,8,6));legend.setBackground(WHITE);legend.setBorder(BorderFactory.createEmptyBorder(4,2,4,2));
        int count=spans.stream().mapToInt(CompareFilesService.MatchSpan::number).max().orElse(0);
        if(count==0)legend.add(new JLabel("No exact normalized token spans were matched."));
        for(int i=1;i<=count;i++){JLabel item=new JLabel("Match "+i);item.setFont(new Font("Segoe UI",Font.BOLD,12));item.setForeground(TEXT);item.setOpaque(true);item.setBorder(BorderFactory.createEmptyBorder(4,7,4,7));item.setBackground(MATCH_COLORS[(i-1)%MATCH_COLORS.length]);legend.add(item);}
        return legend;
    }

    private void refreshDatabaseList(){
        try{List<SqliteShuffleGuard.StoredDocument> docs=index.storedDocuments().stream().sorted(Comparator.comparing(SqliteShuffleGuard.StoredDocument::source,String.CASE_INSENSITIVE_ORDER)).toList();databaseModel.clear();for(var doc:docs)databaseModel.addElement(doc);}
        catch(Exception ex){message(rootMessage(ex));}
    }

    private JPanel section(String title,Component content){return section(title,null,content);}

    private JPanel section(String title,String subtitle,Component content){
        JPanel panel=new JPanel(new BorderLayout(8,10));panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),BorderFactory.createEmptyBorder(10,12,10,12)));
        JPanel heading=new JPanel(new BorderLayout(2,3));heading.setBackground(WHITE);
        JLabel label=new JLabel(title);label.setFont(new Font("Segoe UI",Font.BOLD,14));label.setForeground(TEXT);heading.add(label,BorderLayout.NORTH);
        if(subtitle!=null&&!subtitle.isBlank()){JLabel hint=new JLabel(subtitle);hint.setFont(new Font("Segoe UI",Font.PLAIN,12));hint.setForeground(MUTED);heading.add(hint,BorderLayout.CENTER);}
        panel.add(heading,BorderLayout.NORTH);panel.add(content,BorderLayout.CENTER);return panel;
    }

    private JButton button(String text,boolean primary){
        JButton button=new JButton(text);button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI",Font.BOLD,12));button.setFocusPainted(false);button.setOpaque(true);button.setContentAreaFilled(true);button.setBorderPainted(true);
        button.setBackground(primary?BLUE:WHITE);button.setForeground(primary?WHITE:TEXT);
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?BLUE:BORDER),BorderFactory.createEmptyBorder(7,14,7,14)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private Font systemFont(int style){Font base=UIManager.getFont("Label.font");return new Font(base==null?"Segoe UI":base.getFamily(),style,base==null?12:base.getSize());}
    private String percent(double score){return String.format(Locale.ROOT,"%.1f%%",score*100.0);}
    private boolean contains(DefaultListModel<Path> model,Path path){for(int i=0;i<model.size();i++)if(model.get(i).equals(path))return true;return false;}
    private void message(String text){JOptionPane.showMessageDialog(frame,text,"ShuffleGuard",JOptionPane.INFORMATION_MESSAGE);}
    private String rootMessage(Exception e){Throwable root=e;while(root.getCause()!=null)root=root.getCause();return root.getMessage()==null?root.toString():root.getMessage();}
    private void close(){try{if(index!=null)index.close();}catch(Exception ignored){}frame.dispose();}

    private static final Border CELL_BORDER=BorderFactory.createEmptyBorder(5,8,5,8);
    private static final class PathRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);setText(((Path)value).getFileName().toString());setFont(new Font("Segoe UI",Font.PLAIN,12));setForeground(TEXT);setBackground(selected?BLUE_PALE:WHITE);setBorder(CELL_BORDER);return this;}
    }
    private static final class StoredDocumentRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);var doc=(SqliteShuffleGuard.StoredDocument)value;setText(Path.of(doc.source()).getFileName()+"  ·  "+doc.mode());setFont(new Font("Segoe UI",Font.PLAIN,12));setForeground(TEXT);setBackground(selected?BLUE_PALE:WHITE);setBorder(CELL_BORDER);setToolTipText(doc.source());return this;}
    }
    private static final class MatchRenderer extends DefaultListCellRenderer{
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);var match=(StoredMatch)value;setText(String.format(Locale.ROOT,"%.1f%%  —  %s",match.match().score()*100,Path.of(match.document().source()).getFileName()));setFont(new Font("Segoe UI",Font.BOLD,12));setForeground(selected?TEXT:GREEN);setBackground(selected?BLUE_PALE:WHITE);setBorder(CELL_BORDER);setToolTipText(match.document().source());return this;}
    }
    private static final class ScoreRenderer extends javax.swing.table.DefaultTableCellRenderer{
        private final Color scoreColor;
        private ScoreRenderer(Color scoreColor){this.scoreColor=scoreColor;setHorizontalAlignment(SwingConstants.CENTER);}
        @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column){
            super.getTableCellRendererComponent(table,value,selected,focus,row,column);
            setHorizontalAlignment(SwingConstants.CENTER);setFont(new Font("Segoe UI",Font.BOLD,12));
            setForeground(selected?TEXT:scoreColor);setBackground(selected?BLUE_PALE:(row%2==0?WHITE:new Color(249,251,254)));
            setBorder(BorderFactory.createEmptyBorder(4,8,4,8));return this;
        }
    }
}
