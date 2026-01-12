import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Random;
import javax.sound.sampled.*;

public class Main extends JPanel implements KeyListener {

    int up, down, left, right;
    int questionCount = 0;
    int correctCount = 0;

    long questionStartTime;
    long totalOverTime = 0;

    long fixedElapsedSec = 0;
    long fixedOverSec = 0;

    boolean gameFinished = false;

    boolean showResultMark = false;
    boolean lastCorrect = false;

    Timer repaintTimer;
    Random rand = new Random();

    public Main() {
        setFocusable(true);
        addKeyListener(this);

        showTitle();
        nextQuestion();

        repaintTimer = new Timer(100, e -> repaint());
        repaintTimer.start();
    }

    void showTitle() {
        JOptionPane.showMessageDialog(
                this,
                "一番大きい数字を選べ！\n\n上下左右キーで\n一番大きい数字を選択",
                "スタート",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    void nextQuestion() {
        up = rand.nextInt(99) + 1;
        down = rand.nextInt(99) + 1;
        left = rand.nextInt(99) + 1;
        right = rand.nextInt(99) + 1;

        questionStartTime = System.currentTimeMillis();
        showResultMark = false;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        long elapsedSec;
        long overSec;

        if (gameFinished) {
            elapsedSec = fixedElapsedSec;
            overSec = fixedOverSec;
        } else {
            elapsedSec = (System.currentTimeMillis() - questionStartTime) / 1000;
            overSec = Math.max(0, elapsedSec - 3);
        }

        int displayQuestion = gameFinished ? 10 : questionCount + 1;

        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 24));

        g.drawString("↑ " + up, 220, 100);
        g.drawString("↓ " + down, 220, 350);
        g.drawString("← " + left, 100, 230);
        g.drawString("→ " + right, 350, 230);

        g.setFont(new Font("Arial", Font.PLAIN, 16));
        g.drawString("問題: " + displayQuestion + " / 10", 20, 30);
        g.drawString("経過時間: " + elapsedSec + " 秒", 20, 55);
        g.drawString("超過時間: " + overSec + " 秒", 20, 75);

        if (showResultMark) {
            g.setFont(new Font("Arial", Font.BOLD, 80));
            if (lastCorrect) {
                g.setColor(Color.RED);
                g.drawString("○", 230, 260);
            } else {
                g.setColor(Color.CYAN);
                g.drawString("×", 230, 260);
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {

        if (gameFinished || showResultMark) return;

        int selected = 0;

        if (e.getKeyCode() == KeyEvent.VK_UP) selected = up;
        if (e.getKeyCode() == KeyEvent.VK_DOWN) selected = down;
        if (e.getKeyCode() == KeyEvent.VK_LEFT) selected = left;
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) selected = right;

        int max = Math.max(Math.max(up, down), Math.max(left, right));

        long elapsedSec = (System.currentTimeMillis() - questionStartTime) / 1000;
        long overSec = Math.max(0, elapsedSec - 3);

        lastCorrect = (selected == max);
        showResultMark = true;

        // ★ ピンポーン / ブブー
        new Thread(() -> {
            if (lastCorrect) {
                playTone(1000, 150);  // ピン
                playTone(1400, 250);  // ポーン
            } else {
                playTone(300, 250);   // ブ
                playTone(180, 400);   // ブー
            }
        }).start();

        if (lastCorrect) correctCount++;
        totalOverTime += overSec;
        questionCount++;

        repaint();

        new Timer(500, ev -> {
            ((Timer) ev.getSource()).stop();
            if (questionCount >= 10) {
                finishGame(elapsedSec, overSec);
            } else {
                nextQuestion();
            }
        }).start();
    }

    void finishGame(long elapsedSec, long overSec) {

        gameFinished = true;

        fixedElapsedSec = elapsedSec;
        fixedOverSec = overSec;

        repaintTimer.stop();
        repaint();

        int baseScore = correctCount * 10;
        int finalScore = baseScore - (int) totalOverTime;

        JOptionPane.showMessageDialog(
                this,
                "結果発表！\n\n"
                        + "正解数: " + correctCount + "問\n"
                        + "基本点: " + baseScore + "点\n"
                        + "超過時間合計: " + totalOverTime + "秒\n\n"
                        + "最終スコア: " + finalScore + "点",
                "ゲーム終了",
                JOptionPane.INFORMATION_MESSAGE
        );

        System.exit(0);
    }

    // ★ 音生成（そのまま）
    void playTone(int hz, int msec) {
        try {
            float sampleRate = 44100;
            byte[] buf = new byte[1];
            AudioFormat af = new AudioFormat(sampleRate, 8, 1, true, false);
            SourceDataLine sdl = AudioSystem.getSourceDataLine(af);
            sdl.open(af);
            sdl.start();

            for (int i = 0; i < msec * sampleRate / 1000; i++) {
                double angle = i / (sampleRate / hz) * 2.0 * Math.PI;
                buf[0] = (byte) (Math.sin(angle) * 127);
                sdl.write(buf, 0, 1);
            }

            sdl.drain();
            sdl.stop();
            sdl.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame frame = new JFrame("一番大きい数字を選べ！");
        Main game = new Main();

        frame.add(game);
        frame.setSize(500, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}
