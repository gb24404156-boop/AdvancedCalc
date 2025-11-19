// AdvancedCalc.java
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.text.DecimalFormat;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdvancedCalc extends JFrame {
    private final JTextField display = new JTextField();
    private final DefaultListModel<String> historyModel = new DefaultListModel<>();
    private final JList<String> historyList = new JList<>(historyModel);
    private double memory = 0.0;
    private final DecimalFormat fmt = new DecimalFormat("0.##########");

    public AdvancedCalc() {
        setTitle("Advanced GUI Calculator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(680, 420);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8,8));

        // Top display
        display.setEditable(false);
        display.setFont(new Font("SansSerif", Font.PLAIN, 28));
        display.setHorizontalAlignment(SwingConstants.RIGHT);
        display.setBorder(new EmptyBorder(10,10,10,10));
        add(display, BorderLayout.NORTH);

        // Buttons panel
        JPanel left = new JPanel(new BorderLayout(6,6));
        left.setBorder(new EmptyBorder(6,6,6,6));
        left.add(buildButtonsPanel(), BorderLayout.CENTER);
        left.add(buildFunctionRow(), BorderLayout.NORTH);

        // History panel
        JPanel right = new JPanel(new BorderLayout(6,6));
        right.setPreferredSize(new Dimension(220, 0));
        right.setBorder(BorderFactory.createTitledBorder("History"));
        historyList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane hs = new JScrollPane(historyList);
        right.add(hs, BorderLayout.CENTER);
        JButton clearHistory = new JButton("Clear");
        clearHistory.addActionListener(e -> historyModel.clear());
        right.add(clearHistory, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.75);
        add(split, BorderLayout.CENTER);

        // keyboard support
        addKeyBindings();

        setVisible(true);
    }

    private JPanel buildFunctionRow() {
        JPanel p = new JPanel(new GridLayout(1,6,6,6));
        String[] ops = {"MC","MR","M+","M-","←","C"};
        for (String s : ops) {
            JButton b = new JButton(s);
            b.addActionListener(e -> onFunction(s));
            p.add(b);
        }
        return p;
    }

    private JPanel buildButtonsPanel() {
        String[] labels = {
                "(",")","%","/",
                "7","8","9","*",
                "4","5","6","-",
                "1","2","3","+",
                "±","0",".","=",
        };
        JPanel panel = new JPanel(new GridLayout(5,4,6,6));
        for (String lab : labels) {
            JButton b = new JButton(lab);
            b.setFont(new Font("SansSerif", Font.BOLD, 18));
            b.addActionListener(e -> onButton(lab));
            panel.add(b);
        }
        return panel;
    }

    private void onFunction(String cmd) {
        switch (cmd) {
            case "C":
                display.setText("");
                break;
            case "←":
                String t = display.getText();
                if (!t.isEmpty()) display.setText(t.substring(0, t.length()-1));
                break;
            case "MC":
                memory = 0.0;
                break;
            case "MR":
                display.setText(fmt.format(memory));
                break;
            case "M+":
                try {
                    double v = eval(display.getText());
                    memory += v;
                } catch (Exception ex) { /* ignore */ }
                break;
            case "M-":
                try {
                    double v2 = eval(display.getText());
                    memory -= v2;
                } catch (Exception ex) { /* ignore */ }
                break;
        }
    }

    private void onButton(String lab) {
        if (lab.equals("=")) {
            try {
                String expr = display.getText();
                double res = eval(expr);
                String line = expr + " = " + fmt.format(res);
                historyModel.add(0, line);
                display.setText(fmt.format(res));
            } catch (Exception ex) {
                display.setText("Error");
            }
            return;
        }
        if (lab.equals("±")) {
            String t = display.getText();
            if (t.startsWith("-")) display.setText(t.substring(1));
            else display.setText("-" + t);
            return;
        }
        // append normal
        display.setText(display.getText() + lab);
    }

    // Add keyboard shortcut support
    private void addKeyBindings() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;
            char ch = e.getKeyChar();
            int kc = e.getKeyCode();
            if (Character.isDigit(ch) || "+-*/().%".indexOf(ch) >= 0 || ch == '.') {
                display.setText(display.getText() + ch);
            } else if (kc == KeyEvent.VK_ENTER) {
                onButton("=");
            } else if (kc == KeyEvent.VK_BACK_SPACE) {
                onFunction("←");
            } else if (kc == KeyEvent.VK_ESCAPE) {
                onFunction("C");
            }
            return false;
        });
    }

    // --- Expression evaluation using Shunting-yard to RPN -> eval RPN ---
    private double eval(String expr) throws Exception {
        if (expr == null || expr.trim().isEmpty()) return 0.0;
        List<String> tokens = tokenize(expr);
        List<String> rpn = infixToRPN(tokens);
        return evalRPN(rpn);
    }

    private List<String> tokenize(String s) throws Exception {
        List<String> out = new ArrayList<>();
        String trimmed = s.replaceAll("\\s+", "");
        Pattern p = Pattern.compile("\\d*\\.?\\d+|[()+\\-*/%]");
        Matcher m = p.matcher(trimmed);
        int idx=0;
        while (m.find()) {
            if (m.start() != idx) throw new Exception("Invalid token at " + idx);
            out.add(m.group());
            idx = m.end();
        }
        if (idx != trimmed.length()) throw new Exception("Invalid tokenization");
        // handle unary minus: convert to "0" and "-" when unary appears at start or after "(" or operator
        List<String> fixed = new ArrayList<>();
        for (int i=0;i<out.size();i++) {
            String t = out.get(i);
            if (t.equals("-")) {
                if (i==0 || "(".equals(out.get(i-1)) || "+-*/%".contains(out.get(i-1))) {
                    fixed.add("0");
                }
            }
            fixed.add(t);
        }
        return fixed;
    }

    private int precedence(String op) {
        if (op.equals("+") || op.equals("-")) return 1;
        if (op.equals("*") || op.equals("/") || op.equals("%")) return 2;
        return 0;
    }

    private List<String> infixToRPN(List<String> tokens) throws Exception {
        List<String> out = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();
        for (String t : tokens) {
            if (t.matches("\\d*\\.?\\d+")) {
                out.add(t);
            } else if ("+-*/%".contains(t)) {
                while (!stack.isEmpty() && !"(".equals(stack.peek()) &&
                        (precedence(stack.peek()) >= precedence(t))) {
                    out.add(stack.pop());
                }
                stack.push(t);
            } else if ("(".equals(t)) {
                stack.push(t);
            } else if (")".equals(t)) {
                while (!stack.isEmpty() && !"(".equals(stack.peek())) out.add(stack.pop());
                if (stack.isEmpty() || !"(".equals(stack.pop())) throw new Exception("Mismatched paren");
            } else {
                throw new Exception("Unknown token: " + t);
            }
        }
        while (!stack.isEmpty()) {
            String s = stack.pop();
            if ("()".contains(s)) throw new Exception("Mismatched paren");
            out.add(s);
        }
        return out;
    }

    private double evalRPN(List<String> rpn) throws Exception {
        Deque<Double> st = new ArrayDeque<>();
        for (String t : rpn) {
            if (t.matches("\\d*\\.?\\d+")) {
                st.push(Double.parseDouble(t));
            } else {
                if (st.size() < 2) throw new Exception("Invalid expression");
                double b = st.pop();
                double a = st.pop();
                switch (t) {
                    case "+": st.push(a+b); break;
                    case "-": st.push(a-b); break;
                    case "*": st.push(a*b); break;
                    case "/":
                        if (b == 0) throw new Exception("Divide by zero");
                        st.push(a/b); break;
                    case "%":
                        if (b == 0) throw new Exception("Modulo by zero");
                        st.push(a % b); break;
                    default: throw new Exception("Unknown op " + t);
                }
            }
        }
        if (st.size() != 1) throw new Exception("Invalid final stack");
        return st.pop();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdvancedCalc());
    }
}
