package shuffleguard;

import shuffleguard.core.TextTokenizer;
import shuffleguard.l1.Candidate;
import shuffleguard.l1.InvertedFingerprintIndex;
import shuffleguard.l1.Winnower;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public final class DemoWindow {
    private final JTextArea database = new JTextArea("A short sample document with words that can be searched.\n\nAnother sample about algorithms and data structures.", 12, 34);
    private final JTextArea query = new JTextArea("A short sample document with words that can be searched.", 8, 34);
    private final JCheckBox allCandidates = new JCheckBox("C = database size", true);
    private final JSpinner candidateLimit = new JSpinner(new SpinnerNumberModel(2, 1, 100000, 1));
    private final JTextArea output = new JTextArea(8, 34);

    public static void open() {
        SwingUtilities.invokeLater(() -> new DemoWindow().show());
    }

    private void show() {
        JFrame frame = new JFrame("ShuffleGuard L1 Demo");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(8, 8));
        JPanel inputs = new JPanel(new GridLayout(1, 2, 8, 8));
        inputs.add(panel("Database documents (separate with a blank line)", new JScrollPane(database)));
        inputs.add(panel("Query document", new JScrollPane(query)));
        frame.add(inputs, BorderLayout.CENTER);

        output.setEditable(false);
        JPanel bottom = new JPanel(new BorderLayout(6, 6));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(allCandidates);
        controls.add(new JLabel("Custom C:"));
        controls.add(candidateLimit);
        JButton check = new JButton("Check L1 candidates");
        controls.add(check);
        bottom.add(controls, BorderLayout.NORTH);
        bottom.add(new JScrollPane(output), BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);
        allCandidates.addActionListener(e -> candidateLimit.setEnabled(!allCandidates.isSelected()));
        candidateLimit.setEnabled(false);
        check.addActionListener(e -> runCheck());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel panel(String title, Component content) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void runCheck() {
        List<String> docs = splitDocuments(database.getText());
        TextTokenizer tokenizer = new TextTokenizer();
        Winnower winnower = new Winnower(10, 8, 1_000_000_007L, 1004L);
        InvertedFingerprintIndex index = new InvertedFingerprintIndex(winnower);
        int added = 0;
        for (String raw : docs) {
            List<String> tokens = tokenizer.tokenize(raw);
            if (!tokens.isEmpty()) index.add("doc-" + (++added), tokens);
        }
        List<String> queryTokens = tokenizer.tokenize(query.getText());
        int c = allCandidates.isSelected() ? index.documentCount() : (Integer) candidateLimit.getValue();
        List<Candidate> found = index.query(queryTokens, 1, Math.max(1, c));
        StringBuilder text = new StringBuilder("Indexed documents: ").append(index.documentCount())
                .append("\nConfigured C: ").append(c)
                .append("\nL1 threshold: one shared fingerprint\n\n");
        if (found.isEmpty()) text.append("No L1 candidates.");
        for (Candidate candidate : found)
            text.append(candidate.docId()).append(" — shared fingerprints: ")
                    .append(candidate.sharedFingerprints()).append('\n');
        output.setText(text.toString());
    }

    private List<String> splitDocuments(String raw) {
        List<String> docs = new ArrayList<>();
        for (String part : raw.split("\\R\\s*\\R")) if (!part.isBlank()) docs.add(part.trim());
        return docs;
    }
}
