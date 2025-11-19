import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class CalcGUI extends JFrame {
    private JTextField display;
    private StringBuilder current = new StringBuilder();

    public CalcGUI() {
        setTitle("규범이 계산기");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(300, 400);
        setLayout(new BorderLayout());

        display = new JTextField();
        display.setEditable(false);
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(display, BorderLayout.NORTH);

        String[] buttons = {
                "7","8","9","/",
                "4","5","6","*",
                "1","2","3","-",
                "0",".","=","+"
        };

        JPanel panel = new JPanel(new GridLayout(4,4,5,5));

        for (String t : buttons) {
            JButton b = new JButton(t);
            b.setFont(new Font("SansSerif", Font.PLAIN, 18));
            b.addActionListener(e -> onClick(t));
            panel.add(b);
        }

        add(panel, BorderLayout.CENTER);

        JButton clearBtn = new JButton("C");
        clearBtn.addActionListener(e -> {
            current.setLength(0);
            display.setText("");
        });

        add(clearBtn, BorderLayout.SOUTH);

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void onClick(String t) {
        if (t.equals("=")) {
            try {
                double result = evalExpression(current.toString());
                display.setText(String.valueOf(result));
                current.setLength(0);
                current.append(result);
            } catch (Exception e) {
                display.setText("오류");
                current.setLength(0);
            }
        } else {
            current.append(t);
            display.setText(current.toString());
        }
    }

    private double evalExpression(String expr) throws Exception {
        expr = expr.replaceAll("\\s+", "");
        char[] ops = {'+','-','*','/'};

        for (char op : ops) {
            int idx = expr.indexOf(op, 1);
            if (idx > 0) {
                double a = Double.parseDouble(expr.substring(0, idx));
                double b = Double.parseDouble(expr.substring(idx+1));

                switch (op) {
                    case '+': return a + b;
                    case '-': return a - b;
                    case '*': return a * b;
                    case '/':
                        if (b == 0) throw new Exception("0 나누기 불가");
                        return a / b;
                }
            }
        }
        return Double.parseDouble(expr);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CalcGUI::new);
    }
}
