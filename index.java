import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.prefs.Preferences;
import javax.swing.*;

public class index {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            new KirillBattle();
        });
    }
}

class KirillBattle extends JFrame {
    private static final int FINAL_WAVE = 6;
    private static final int SPECIAL_THRESHOLD = 5;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final Random random = new Random();
    private final Preferences preferences = Preferences.userNodeForPackage(KirillBattle.class);
    private final List<Enemy> enemies = new ArrayList<>();
    private final String[] easyWords = {
        "баатар", "ном", "уул", "сар", "ус", "хүүхэд", "гэр", "морь", "сайн", "мал",
        "наран", "цас", "гэрэл", "нуур", "тэнгэр", "зам"
    };
    private final String[] hardWords = {
        "ирээдүй", "мэргэжил", "байгаль", "эрэлхий", "хөдлөл", "хамтрал",
        "хүчит", "энхрий", "туршлага", "чадвар", "залуус", "бүтээлч"
    };
    private final String[] bossWords = {"мангас", "харанхуй", "баатар", "тэмцэл", "ялалт"};

    private final GamePanel gamePanel = new GamePanel();
    private final JTextField input = new JTextField();
    private final JLabel scoreLabel = new JLabel("0");
    private final JLabel healthLabel = new JLabel("♥ ♥ ♥");
    private final JLabel waveLabel = new JLabel("1 / 6");
    private final JLabel comboLabel = new JLabel("0 / 5");
    private final JLabel targetLabel = new JLabel("0 / 6");
    private final JLabel bestLabel = new JLabel();
    private final JButton specialButton = new JButton("⚡ ТУСГАЙ ЦОХИЛТ · 0/5");
    private final JProgressBar progressBar = new JProgressBar();
    private final JProgressBar bossBar = new JProgressBar();
    private final JPanel hud = new JPanel(new BorderLayout());

    private Timer animationTimer;
    private Timer spawnTimer;
    private int wave = 1;
    private int score;
    private int bestScore;
    private int destroyed;
    private int combo;
    private int totalKeys;
    private int correctKeys;
    private int health = 3;
    private int shieldCharges;
    private int bossHealth;
    private int bossMaxHealth;
    private int requiredKills;
    private int speedUpgrade;
    private int scoreUpgrade;
    private int comboUpgrade;
    private int specialCharge;
    private long startedAt;
    private long lastFrameAt;
    private boolean running;
    private boolean bossWave;
    private boolean specialReady;

    KirillBattle() {
        super("Кирилл Бэттл · Roguelite");
        bestScore = preferences.getInt("bestScore", 0);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1080, 720);
        setMinimumSize(new Dimension(780, 600));
        setLocationRelativeTo(null);
        setContentPane(root);

        root.add(createMenuPanel(), "menu");
        root.add(createGamePanel(), "game");
        cards.show(root, "menu");
        setVisible(true);
    }

    private JPanel createMenuPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(8, 11, 29));
        panel.setBorder(BorderFactory.createEmptyBorder(42, 52, 42, 52));

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1;
        gc.anchor = GridBagConstraints.WEST;

        JLabel kicker = new JLabel("МОНГОЛ ҮСГИЙН ROGUELITE");
        kicker.setForeground(new Color(168, 237, 99));
        kicker.setFont(new Font("SansSerif", Font.BOLD, 14));
        panel.add(kicker, gc);

        gc.gridy++;
        JLabel title = new JLabel("<html><div style='font-size:54px'>Шивээд <span style='color:#79ddff'>бууда!</span></div></html>");
        title.setForeground(new Color(238, 243, 255));
        panel.add(title, gc);

        gc.gridy++;
        JLabel copy = new JLabel(
            "<html><div style='width:600px;font-size:16px;color:#aab5d1;line-height:1.6'>" +
                "6 үеийн сансрын тулаанд амьд үлд. Дайснаа шивж устга, boss-уудыг ялж, " +
                "үе бүрийн дараа шинэ чадвар сонго. Combo-гоо цэнэглээд тусгай цохилт ашигла!</div></html>");
        gc.insets = new Insets(8, 0, 0, 0);
        panel.add(copy, gc);

        gc.gridy++;
        gc.insets = new Insets(24, 0, 0, 0);
        bestLabel.setText("🏆 Шилдэг оноо: " + bestScore);
        bestLabel.setForeground(new Color(255, 202, 97));
        bestLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        panel.add(bestLabel, gc);

        gc.gridy++;
        gc.insets = new Insets(22, 0, 0, 0);
        JButton start = createButton("ШИНЭ АЯЛАЛ ЭХЛҮҮЛЭХ  →", new Color(168, 237, 99), 290);
        start.addActionListener(e -> startRun());
        panel.add(start, gc);

        gc.gridy++;
        gc.insets = new Insets(18, 0, 0, 0);
        JLabel hint = new JLabel("Эхлэгчдэд: богино үг сонго • Space: тусгай цохилт");
        hint.setForeground(new Color(130, 145, 180));
        hint.setFont(new Font("SansSerif", Font.PLAIN, 13));
        panel.add(hint, gc);

        JPanel preview = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(15, 22, 52));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g.setColor(new Color(255, 126, 182));
                g.fillRoundRect(55, 55, 104, 70, 28, 28);
                g.fillRoundRect(235, 138, 108, 72, 28, 28);
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 16));
                g.drawString("уул", 87, 97);
                g.drawString("баатар", 253, 182);
                g.setPaint(new GradientPaint(190, 250, new Color(102, 220, 255), 205, 325, new Color(102, 220, 255, 8)));
                g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(205, 295, 110, 125);
                g.setColor(new Color(102, 220, 255));
                int[] x = {150, 178, 192, 205, 218, 232, 260};
                int[] y = {325, 280, 280, 235, 280, 280, 325};
                g.fillPolygon(x, y, x.length);
                g.setColor(new Color(168, 237, 99, 150));
                g.fillOval(195, 316, 20, 42);
                g.setColor(new Color(102, 220, 255, 120));
                g.drawLine(200, 275, 125, 125);
                g.dispose();
            }
        };
        preview.setOpaque(false);
        preview.setPreferredSize(new Dimension(380, 390));
        gc.gridx = 1;
        gc.gridy = 0;
        gc.gridheight = 7;
        gc.weightx = .6;
        gc.weighty = 1;
        gc.anchor = GridBagConstraints.CENTER;
        gc.insets = new Insets(0, 28, 0, 0);
        panel.add(preview, gc);
        return panel;
    }

    private JPanel createGamePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(8, 11, 29));

        hud.setOpaque(false);
        hud.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        JPanel top = new JPanel(new GridLayout(1, 5, 8, 0));
        top.setOpaque(false);
        top.add(hudCard("ОНОО", scoreLabel));
        top.add(hudCard("АМЬ", healthLabel));
        top.add(hudCard("ҮЕ", waveLabel));
        top.add(hudCard("COMBO", comboLabel));
        top.add(hudCard("ЗОРИЛТ", targetLabel));
        hud.add(top, BorderLayout.CENTER);

        progressBar.setStringPainted(false);
        progressBar.setBorderPainted(false);
        progressBar.setBackground(new Color(18, 27, 62));
        progressBar.setForeground(new Color(102, 220, 255));
        progressBar.setPreferredSize(new Dimension(0, 5));
        hud.add(progressBar, BorderLayout.SOUTH);

        bossBar.setStringPainted(true);
        bossBar.setString("BOSS");
        bossBar.setBorderPainted(false);
        bossBar.setBackground(new Color(50, 20, 54));
        bossBar.setForeground(new Color(255, 94, 139));
        bossBar.setPreferredSize(new Dimension(300, 20));
        bossBar.setVisible(false);
        JPanel bossWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        bossWrap.setOpaque(false);
        bossWrap.add(bossBar);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(hud, BorderLayout.NORTH);
        north.add(bossWrap, BorderLayout.SOUTH);
        panel.add(north, BorderLayout.NORTH);
        panel.add(gamePanel, BorderLayout.CENTER);

        JPanel dock = new JPanel(new BorderLayout(12, 0));
        dock.setOpaque(false);
        dock.setBorder(BorderFactory.createEmptyBorder(10, 90, 18, 90));
        input.setHorizontalAlignment(JTextField.CENTER);
        input.setFont(new Font("SansSerif", Font.BOLD, 22));
        input.setForeground(Color.WHITE);
        input.setCaretColor(new Color(102, 220, 255));
        input.setBackground(new Color(10, 15, 38));
        input.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(133, 174, 255, 110), 2, true),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)));
        input.addActionListener(e -> submitWord());
        dock.add(input, BorderLayout.CENTER);

        specialButton.setFocusPainted(false);
        specialButton.setOpaque(true);
        specialButton.setBackground(new Color(33, 39, 68));
        specialButton.setForeground(new Color(170, 181, 209));
        specialButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        specialButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(150, 174, 231, 70), 1, true),
            BorderFactory.createEmptyBorder(0, 16, 0, 16)));
        specialButton.addActionListener(e -> useSpecial());
        specialButton.setEnabled(false);
        dock.add(specialButton, BorderLayout.EAST);
        panel.add(dock, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel hudCard(String title, JLabel value) {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(new Color(14, 21, 49, 220));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(150, 174, 231, 45), 1, true),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        JLabel label = new JLabel(title, SwingConstants.CENTER);
        label.setForeground(new Color(170, 181, 209));
        label.setFont(new Font("SansSerif", Font.BOLD, 10));
        value.setHorizontalAlignment(SwingConstants.CENTER);
        value.setForeground(Color.WHITE);
        value.setFont(new Font("SansSerif", Font.BOLD, 19));
        card.add(label);
        card.add(value);
        return card;
    }

    private JButton createButton(String text, Color background, int width) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(width, 58));
        button.setOpaque(true);
        button.setBackground(background);
        button.setForeground(new Color(17, 22, 46));
        button.setFont(new Font("SansSerif", Font.BOLD, 15));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        return button;
    }

    private void startRun() {
        stopWaveTimers();
        wave = 1;
        score = 0;
        destroyed = 0;
        combo = 0;
        totalKeys = 0;
        correctKeys = 0;
        health = 3;
        shieldCharges = 0;
        speedUpgrade = 0;
        scoreUpgrade = 0;
        comboUpgrade = 0;
        specialCharge = 0;
        specialReady = false;
        specialButton.setEnabled(false);
        specialButton.setBackground(new Color(33, 39, 68));
        specialButton.setForeground(new Color(170, 181, 209));
        specialButton.setText("⚡ ТУСГАЙ ЦОХИЛТ · 0/" + currentComboThreshold());
        startedAt = System.currentTimeMillis();
        enemies.clear();
        cards.show(root, "game");
        beginWave();
    }

    private void beginWave() {
        running = true;
        bossWave = wave % 3 == 0;
        destroyed = 0;
        requiredKills = 5 + wave;
        combo = 0;
        enemies.clear();
        waveLabel.setText(wave + " / " + FINAL_WAVE + (bossWave ? " · BOSS" : ""));
        healthLabel.setText(hearts());
        scoreLabel.setText(String.valueOf(score));
        comboLabel.setText("0 / " + currentComboThreshold());
        targetLabel.setText(bossWave ? "BOSS" : "0 / " + requiredKills);
        progressBar.setMaximum(bossWave ? bossHealthForWave() : requiredKills);
        progressBar.setValue(0);
        progressBar.setStringPainted(!bossWave);
        progressBar.setString(bossWave ? "" : "ҮЕИЙН ЯВЦ");
        bossBar.setVisible(bossWave);

        if (bossWave) {
            bossMaxHealth = bossHealthForWave();
            bossHealth = bossMaxHealth;
            bossBar.setMaximum(bossMaxHealth);
            bossBar.setValue(bossHealth);
            enemies.add(Enemy.boss(randomBossWord(), gamePanel.getWidth() / 2, 95, bossHealth));
            spawnTimer = null;
        } else {
            spawnEnemy();
            int interval = Math.max(560, 1650 - wave * 130 + speedUpgrade * 120);
            spawnTimer = new Timer(interval, e -> spawnEnemy());
            spawnTimer.start();
        }

        lastFrameAt = System.currentTimeMillis();
        if (animationTimer == null || !animationTimer.isRunning()) {
            animationTimer = new Timer(16, e -> updateGame());
            animationTimer.start();
        }
        input.setText("");
        input.requestFocusInWindow();
        gamePanel.repaint();
    }

    private int bossHealthForWave() {
        return wave == FINAL_WAVE ? 6 : 3 + wave / 3;
    }

    private String randomBossWord() {
        return bossWords[random.nextInt(bossWords.length)];
    }

    private String randomWord() {
        String[] pool = wave < 3 ? easyWords : wave < 5
            ? concat(easyWords, hardWords) : hardWords;
        return pool[random.nextInt(pool.length)];
    }

    private String[] concat(String[] first, String[] second) {
        String[] all = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }

    private void spawnEnemy() {
        if (!running || bossWave) return;
        int width = Math.max(780, gamePanel.getWidth());
        int x = 70 + random.nextInt(Math.max(1, width - 140));
        double baseSpeed = 1.15 + wave * .16;
        int roll = random.nextInt(100);
        Enemy enemy;
        if (roll < 18) {
            enemy = new Enemy(randomWord(), x, -35, baseSpeed * 1.8, 1, EnemyType.FAST);
        } else if (roll < 34) {
            enemy = new Enemy(randomWord(), x, -35, baseSpeed * .75, 2, EnemyType.ARMORED);
        } else {
            enemy = new Enemy(randomWord(), x, -35, baseSpeed, 1, EnemyType.NORMAL);
        }
        enemies.add(enemy);
    }

    private void updateGame() {
        if (!running) return;
        long now = System.currentTimeMillis();
        double delta = Math.min(40, now - lastFrameAt) / 16.67;
        lastFrameAt = now;
        double speedMultiplier = Math.max(.45, 1.0 - speedUpgrade * .12);

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);
            if (!enemy.boss) enemy.y += enemy.speed * delta * speedMultiplier;
            if (!enemy.boss && enemy.y > gamePanel.getHeight() - 80) {
                enemies.remove(i);
                loseHealth();
                if (!running) return;
            }
        }
        gamePanel.repaint();
    }

    private void submitWord() {
        if (!running) return;
        String value = input.getText().trim().toLowerCase();
        if (value.isEmpty()) return;

        totalKeys += value.length();
        Enemy targetEnemy = null;
        double highestY = Double.NEGATIVE_INFINITY;
        for (Enemy enemy : enemies) {
            if (enemy.word.equals(value) && enemy.y > highestY) {
                targetEnemy = enemy;
                highestY = enemy.y;
            }
        }

        if (targetEnemy == null) {
            combo = 0;
            comboLabel.setText("0 / " + currentComboThreshold());
            input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 93, 120), 2, true),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));
            Timer reset = new Timer(250, e -> {
                input.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(133, 174, 255, 110), 2, true),
                    BorderFactory.createEmptyBorder(12, 18, 12, 18)));
                ((Timer) e.getSource()).stop();
            });
            reset.start();
        } else {
            correctKeys += value.length();
            targetEnemy.hp--;
            if (targetEnemy.boss) {
                bossHealth--;
                bossBar.setValue(bossHealth);
                if (bossHealth > 0) {
                    targetEnemy.word = randomBossWord();
                    targetLabel.setText(targetEnemy.word);
                }
            }

            if (targetEnemy.hp <= 0) {
                enemies.remove(targetEnemy);
                destroyed++;
                combo++;
                int earned = 10 + Math.min(30, combo * 2);
                score += earned * (1 + scoreUpgrade);
                scoreLabel.setText(String.valueOf(score));
                if (bossWave) {
                    if (bossHealth <= 0) completeWave();
                } else {
                    targetLabel.setText(destroyed + " / " + requiredKills);
                    progressBar.setValue(destroyed);
                    if (destroyed >= requiredKills) completeWave();
                }
            } else {
                combo++;
            }
            chargeSpecial();
            comboLabel.setText(combo + " / " + currentComboThreshold());
            if (running) gamePanel.repaint();
        }
        input.setText("");
    }

    private void chargeSpecial() {
        int threshold = currentComboThreshold();
        while (combo >= threshold) {
            combo -= threshold;
            specialCharge = Math.min(1, specialCharge + 1);
        }
        if (specialCharge > 0 && !specialReady) {
            specialReady = true;
            specialButton.setEnabled(true);
            specialButton.setBackground(new Color(168, 237, 99));
            specialButton.setForeground(new Color(17, 22, 46));
        }
        specialButton.setText(specialReady ? "⚡ ТУСГАЙ ЦОХИЛТ · БЭЛЭН" :
            "⚡ ТУСГАЙ ЦОХИЛТ · " + combo + "/" + threshold);
    }

    private int currentComboThreshold() {
        return Math.max(3, SPECIAL_THRESHOLD - comboUpgrade);
    }

    private void useSpecial() {
        if (!running || !specialReady) return;
        specialReady = false;
        specialCharge = 0;
        specialButton.setEnabled(false);
        specialButton.setBackground(new Color(33, 39, 68));
        specialButton.setForeground(new Color(170, 181, 209));
        specialButton.setText("⚡ ТУСГАЙ ЦОХИЛТ · 0/" + currentComboThreshold());

        if (bossWave) {
            Enemy boss = findBoss();
            if (boss != null) {
                int damage = Math.min(2, bossHealth);
                bossHealth -= damage;
                boss.hp -= damage;
                bossBar.setValue(bossHealth);
                score += 25 * damage;
                scoreLabel.setText(String.valueOf(score));
                if (bossHealth <= 0) {
                    enemies.remove(boss);
                    completeWave();
                } else {
                    boss.word = randomBossWord();
                    targetLabel.setText(boss.word);
                }
            }
        } else {
            if (enemies.isEmpty()) {
                score += 30;
            } else {
                score += enemies.size() * 15;
                destroyed += enemies.size();
                enemies.clear();
            }
            scoreLabel.setText(String.valueOf(score));
            targetLabel.setText(Math.min(destroyed, requiredKills) + " / " + requiredKills);
            progressBar.setValue(Math.min(destroyed, requiredKills));
            if (destroyed >= requiredKills) completeWave();
        }
        gamePanel.repaint();
    }

    private Enemy findBoss() {
        for (Enemy enemy : enemies) {
            if (enemy.boss) return enemy;
        }
        return null;
    }

    private void loseHealth() {
        if (shieldCharges > 0) {
            shieldCharges--;
            gamePanel.showMessage("БАМБАЙ ХАМГААЛЛАА!");
            return;
        }
        health--;
        healthLabel.setText(hearts());
        combo = 0;
        comboLabel.setText("0 / " + currentComboThreshold());
        if (health <= 0) endRun(false);
    }

    private String hearts() {
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < 3; i++) hearts.append(i < health ? "♥ " : "♡ ");
        return hearts.toString().trim();
    }

    private void completeWave() {
        if (!running) return;
        running = false;
        stopWaveTimers();
        enemies.clear();
        bossBar.setVisible(false);
        if (wave >= FINAL_WAVE) {
            endRun(true);
            return;
        }
        showUpgradeChoice();
    }

    private void showUpgradeChoice() {
        Upgrade[] upgrades = {
            new Upgrade("Хурдан хөдөлгүүр", "Дайснуудын хурд 12%-аар буурна.", () -> speedUpgrade++),
            new Upgrade("Онооны үржүүлэгч", "Устгал бүрээс авах оноо нэмэгдэнэ.", () -> scoreUpgrade++),
            new Upgrade("Combo мастер", "Тусгай цохилт 1 combo-оор эрт цэнэглэнэ.", () -> comboUpgrade++),
            new Upgrade("Нэмэлт зүрх", "Нэг амь нэмнэ. Дээд тал нь 3.", () -> health = Math.min(3, health + 1)),
            new Upgrade("Сэргэлт", "2 амь нөхнө.", () -> health = Math.min(3, health + 2)),
            new Upgrade("Энергийн бамбай", "Дараагийн алдах дайралтыг хаана.", () -> shieldCharges++),
            new Upgrade("Цэнэг хадгалах", "Дараагийн үеийг бэлэн тусгай цохилттой эхлүүлнэ.", () -> specialCharge = 1)
        };
        List<Upgrade> choices = new ArrayList<>();
        for (Upgrade upgrade : upgrades) {
            boolean healingUpgrade = upgrade.name.equals("Нэмэлт зүрх") || upgrade.name.equals("Сэргэлт");
            boolean chargeUpgrade = upgrade.name.equals("Цэнэг хадгалах");
            if ((!healingUpgrade || health < 3) && (!chargeUpgrade || specialCharge == 0)) {
                choices.add(upgrade);
            }
        }
        Collections.shuffle(choices, random);
        choices = choices.subList(0, 3);

        JDialog dialog = new JDialog(this, "ҮЕ " + wave + " ДУУСЛАА · НЭГ ШИНЭЧЛЭЛ СОНГО", true);
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(12, 16));
        content.setBackground(new Color(8, 11, 29));
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        JLabel title = new JLabel("Шинэ чадвараа сонго", SwingConstants.CENTER);
        title.setForeground(new Color(238, 243, 255));
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        content.add(title, BorderLayout.NORTH);

        JPanel cardsPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        cardsPanel.setOpaque(false);
        for (Upgrade upgrade : choices) {
            JButton choice = new JButton("<html><div style='text-align:center;width:165px;padding:16px 10px'>" +
                "<span style='font-size:24px;color:#66dcff'>✦</span><br><br>" +
                "<b style='font-size:16px;color:#a8ed63'>" + upgrade.name + "</b><br><br>" +
                "<span style='color:#aab5d1'>" + upgrade.description + "</span></div></html>");
            choice.setFocusPainted(false);
            choice.setOpaque(true);
            choice.setBackground(new Color(18, 27, 62));
            choice.setForeground(Color.WHITE);
            choice.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            choice.setContentAreaFilled(false);
            choice.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(102, 220, 255, 75), 1, true),
                BorderFactory.createEmptyBorder(7, 7, 7, 7)));
            choice.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    choice.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(168, 237, 99), 2, true),
                        BorderFactory.createEmptyBorder(6, 6, 6, 6)));
                    choice.setBackground(new Color(29, 46, 83));
                    choice.repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    choice.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(102, 220, 255, 75), 1, true),
                        BorderFactory.createEmptyBorder(7, 7, 7, 7)));
                    choice.setBackground(new Color(18, 27, 62));
                    choice.repaint();
                }
            });
            choice.addActionListener(e -> {
                upgrade.apply.run();
                dialog.dispose();
                wave++;
                if (specialCharge > 0) {
                    specialReady = true;
                    specialButton.setEnabled(true);
                    specialButton.setBackground(new Color(168, 237, 99));
                    specialButton.setForeground(new Color(17, 22, 46));
                }
                beginWave();
            });
            cardsPanel.add(choice);
        }
        content.add(cardsPanel, BorderLayout.CENTER);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void endRun(boolean victory) {
        running = false;
        stopWaveTimers();
        if (score > bestScore) {
            bestScore = score;
            preferences.putInt("bestScore", bestScore);
            bestLabel.setText("🏆 Шилдэг оноо: " + bestScore);
        }
        int accuracy = totalKeys == 0 ? 100 : Math.min(100, correctKeys * 100 / totalKeys);
        double elapsedMinutes = Math.max((System.currentTimeMillis() - startedAt) / 60000.0, 1.0 / 60.0);
        int wpm = (int) (correctKeys / 5.0 / elapsedMinutes);
        Object[] options = {"Цэс рүү", "Дахин тоглох"};
        int choice = JOptionPane.showOptionDialog(
            this,
            "<html><div style='width:280px;text-align:center'>" +
                "<b style='font-size:23px;color:" + (victory ? "#a8ed63" : "#ff7eb6") + "'>" +
                (victory ? "АЯЛАЛД ЯЛЛАА!" : "ТУЛААН ДУУСЛАА") + "</b><br><br>" +
                "Хүрсэн үе: " + wave + " / " + FINAL_WAVE + "<br>" +
                "Оноо: " + score + "<br>" +
                "Нарийвчлал: " + accuracy + "%<br>" +
                "Хурд: " + wpm + " WPM<br>" +
                "Шилдэг оноо: " + bestScore + "</div></html>",
            "Аяллын үр дүн",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.INFORMATION_MESSAGE,
            null,
            options,
            options[1]);
        if (choice == 1) startRun();
        else cards.show(root, "menu");
    }

    private void stopWaveTimers() {
        if (spawnTimer != null) {
            spawnTimer.stop();
            spawnTimer = null;
        }
        if (animationTimer != null) animationTimer.stop();
    }

    private class GamePanel extends JPanel {
        private final long[] stars = new long[45];
        private String message = "";
        private long messageUntil;

        GamePanel() {
            setBackground(new Color(11, 16, 38));
            setDoubleBuffered(true);
            for (int i = 0; i < stars.length; i++) stars[i] = random.nextInt(10000);
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "special");
            getActionMap().put("special", new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent event) {
                    useSpecial();
                }
            });
        }

        void showMessage(String text) {
            message = text;
            messageUntil = System.currentTimeMillis() + 900;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(11, 16, 38), 0, getHeight(), new Color(20, 32, 75)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setPaint(new RadialGradientPaint(
                new Point(getWidth() / 2, getHeight()),
                Math.max(100, getWidth() * .55f),
                new float[]{0f, 1f},
                new Color[]{new Color(65, 107, 210, 45), new Color(11, 16, 38, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(80, 110, 190, 24));
            for (int y = 60; y < getHeight(); y += 86) g.drawLine(0, y, getWidth(), y);
            for (int x = 20; x < getWidth(); x += 86) g.drawLine(x, 0, x, getHeight());
            g.setColor(new Color(160, 190, 255, 150));
            for (int i = 0; i < stars.length; i++) {
                int x = (int) (stars[i] % Math.max(1, getWidth()));
                int y = (int) ((stars[i] / 7 + System.currentTimeMillis() / 70) % Math.max(1, getHeight()));
                g.fillOval(x, y, 2, 2);
            }
            if (System.currentTimeMillis() < messageUntil) {
                g.setFont(new Font("SansSerif", Font.BOLD, 24));
                g.setColor(new Color(168, 237, 99));
                g.drawString(message, getWidth() / 2 - g.getFontMetrics().stringWidth(message) / 2, 70);
            }

            for (Enemy enemy : enemies) {
                int width = enemy.boss ? 190 : Math.max(82, enemy.word.length() * 18);
                int height = enemy.boss ? 110 : 72;
                Color body = enemy.boss ? new Color(157, 41, 91) :
                    enemy.type == EnemyType.FAST ? new Color(214, 116, 55) :
                    enemy.type == EnemyType.ARMORED ? new Color(86, 91, 157) : new Color(155, 70, 130);
                g.setColor(new Color(255, 126, 182, enemy.boss ? 100 : 65));
                g.fillRoundRect(enemy.x - width / 2 + 8, (int) enemy.y - height / 2 + 10, width, height, 28, 28);
                g.setPaint(new GradientPaint(enemy.x - width / 2, (int) enemy.y - height / 2, body.brighter(),
                    enemy.x + width / 2, (int) enemy.y + height / 2, body.darker()));
                g.fillRoundRect(enemy.x - width / 2, (int) enemy.y - height / 2, width, height, 28, 28);
                g.setColor(enemy.boss ? new Color(255, 196, 97) : new Color(255, 198, 225));
                g.setStroke(new BasicStroke(enemy.boss ? 3 : 1));
                g.drawRoundRect(enemy.x - width / 2, (int) enemy.y - height / 2, width, height, 28, 28);
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, enemy.boss ? 20 : 16));
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(enemy.word, enemy.x - metrics.stringWidth(enemy.word) / 2, (int) enemy.y + 6);
                if (enemy.boss) {
                    g.setFont(new Font("SansSerif", Font.BOLD, 11));
                    g.setColor(new Color(255, 220, 150));
                    String label = "BOSS  ·  " + bossHealth + " HP";
                    g.drawString(label, enemy.x - g.getFontMetrics().stringWidth(label) / 2, (int) enemy.y - 27);
                } else if (enemy.hp > 1) {
                    g.setFont(new Font("SansSerif", Font.BOLD, 11));
                    g.setColor(new Color(255, 230, 160));
                    g.drawString("×" + enemy.hp, enemy.x + width / 2 - 18, (int) enemy.y - height / 2 + 16);
                }
            }

            int shipX = getWidth() / 2;
            int shipY = getHeight() - 46;
            g.setColor(new Color(102, 220, 255, 30));
            g.fillOval(shipX - 56, shipY - 38, 112, 82);
            int[] xPoints = {shipX - 34, shipX - 16, shipX - 8, shipX, shipX + 8, shipX + 16, shipX + 34};
            int[] yPoints = {shipY + 24, shipY + 2, shipY + 2, shipY - 26, shipY + 2, shipY + 2, shipY + 24};
            g.setPaint(new GradientPaint(shipX - 35, shipY - 20, new Color(181, 249, 255),
                shipX + 35, shipY + 25, new Color(81, 110, 225)));
            g.fillPolygon(xPoints, yPoints, xPoints.length);
            g.setColor(new Color(168, 237, 99, 150));
            g.fillOval(shipX - 8, shipY + 18, 16, 24);
            g.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color outline;

        RoundedPanel(Color fill, Color outline) {
            this.fill = fill;
            this.outline = outline;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.setColor(outline);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class GradientPanel extends JPanel {
        private final Color top;
        private final Color bottom;

        GradientPanel(Color top, Color bottom) {
            this.top = top;
            this.bottom = bottom;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, top, getWidth(), getHeight(), bottom));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private enum EnemyType { NORMAL, FAST, ARMORED, BOSS }

    private static class Enemy {
        String word;
        final int x;
        double y;
        final double speed;
        int hp;
        final boolean boss;
        final EnemyType type;

        Enemy(String word, int x, double y, double speed, int hp, EnemyType type) {
            this.word = word;
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.hp = hp;
            this.type = type;
            this.boss = false;
        }

        private Enemy(String word, int x, double y, int hp) {
            this.word = word;
            this.x = x;
            this.y = y;
            this.speed = 0;
            this.hp = hp;
            this.type = EnemyType.BOSS;
            this.boss = true;
        }

        static Enemy boss(String word, int x, double y, int hp) {
            return new Enemy(word, x, y, hp);
        }
    }

    private static class Upgrade {
        final String name;
        final String description;
        final Runnable apply;

        Upgrade(String name, String description, Runnable apply) {
            this.name = name;
            this.description = description;
            this.apply = apply;
        }
    }
}
