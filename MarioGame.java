import javax.swing.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class MarioGame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Super Mario Adventure Ultimate Edition");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            GamePanel panel = new GamePanel();
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.startGame();
        });
    }
}

class GamePanel extends JPanel implements KeyListener {

    // ─── Constants ──────────────────────────────────────────────────────────
    static final int W = 1000, H = 560;
    static final int GROUND_Y = 460;
    static final int TILE = 40;
    static final double GRAVITY = 0.65;
    static final double MAX_FALL = 14;

    // ─── Game State ─────────────────────────────────────────────────────────
    enum State { TITLE, PLAYING, GAME_OVER, LEVEL_COMPLETE }
    State state = State.TITLE;

    // ─── Player ─────────────────────────────────────────────────────────────
    Player player;
    int score, lives, coinsCollected, enemiesDefeated;
    boolean win;
    double cameraX;

    // ─── Level Objects ──────────────────────────────────────────────────────
    List<Platform> platforms;
    List<Coin> coins;
    List<Enemy> enemies;
    List<QuestionBlock> qBlocks;
    List<Pipe> pipes;
    List<Particle> particles;
    List<FloatingText> floatingTexts;
    List<Cloud> clouds;
    List<Hill> hills;
    List<Bush> bushes;
    int levelLength;

    // ─── Input ──────────────────────────────────────────────────────────────
    Set<Integer> keysDown = new HashSet<>();

    // ─── Animation ──────────────────────────────────────────────────────────
    int frameCount = 0;
    int titleBlink = 0;

    // ─── Timing ─────────────────────────────────────────────────────────────
    javax.swing.Timer timer;
    static final int FPS = 60;
    static final int TICK_MS = 1000 / FPS;

    // ─── Sound ──────────────────────────────────────────────────────────────
    boolean soundEnabled = true;

    // ─── Constructor ────────────────────────────────────────────────────────
    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(92, 148, 252));
        setFocusable(true);
        addKeyListener(this);
        initLevel();
    }

    void initLevel() {
        player = new Player(80, GROUND_Y - 50);
        score = 0; lives = 3; coinsCollected = 0; enemiesDefeated = 0;
        win = false; cameraX = 0;

        levelLength = 4200;

        platforms = new ArrayList<>();
        platforms.add(new Platform(250, 370, 150, 20));
        platforms.add(new Platform(480, 310, 140, 20));
        platforms.add(new Platform(750, 260, 150, 20));
        platforms.add(new Platform(1050, 330, 160, 20));
        platforms.add(new Platform(1300, 270, 140, 20));
        platforms.add(new Platform(1600, 300, 180, 20));
        platforms.add(new Platform(1900, 240, 160, 20));
        platforms.add(new Platform(2250, 310, 140, 20));
        platforms.add(new Platform(2600, 260, 150, 20));
        platforms.add(new Platform(2950, 330, 160, 20));
        platforms.add(new Platform(3300, 270, 140, 20));
        platforms.add(new Platform(3600, 300, 180, 20));
        platforms.add(new StairBlock(3850, GROUND_Y - TILE, TILE, TILE));
        platforms.add(new StairBlock(3850 + TILE, GROUND_Y - TILE, TILE, TILE));
        platforms.add(new StairBlock(3850 + TILE * 2, GROUND_Y - TILE * 2, TILE, TILE));
        platforms.add(new StairBlock(3850 + TILE * 3, GROUND_Y - TILE * 2, TILE, TILE));
        platforms.add(new StairBlock(3850 + TILE * 4, GROUND_Y - TILE * 3, TILE, TILE));

        coins = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            coins.add(new Coin(230 + i * 130, 100 + (int)(Math.random() * 220)));
        }
        // Bonus coin arcs on platforms
        coins.add(new Coin(300, 330)); coins.add(new Coin(330, 330)); coins.add(new Coin(360, 330));
        coins.add(new Coin(530, 270)); coins.add(new Coin(560, 270));
        coins.add(new Coin(800, 220)); coins.add(new Coin(830, 220)); coins.add(new Coin(860, 220));

        enemies = new ArrayList<>();
        enemies.add(new Enemy(650, GROUND_Y - 42, 580, 800, 1.8));
        enemies.add(new Enemy(1100, GROUND_Y - 42, 1020, 1250, 2.2));
        enemies.add(new Enemy(1550, GROUND_Y - 42, 1450, 1700, 2.0));
        enemies.add(new Enemy(2100, GROUND_Y - 42, 2000, 2300, 2.5));
        enemies.add(new Enemy(2700, GROUND_Y - 42, 2550, 2850, 2.0));
        enemies.add(new Enemy(3100, GROUND_Y - 42, 3000, 3250, 2.3));
        enemies.add(new Enemy(3500, GROUND_Y - 42, 3350, 3650, 2.8));

        qBlocks = new ArrayList<>();
        qBlocks.add(new QuestionBlock(400, 280));
        qBlocks.add(new QuestionBlock(700, 220));
        qBlocks.add(new QuestionBlock(1200, 240));
        qBlocks.add(new QuestionBlock(1700, 250));
        qBlocks.add(new QuestionBlock(2100, 200));
        qBlocks.add(new QuestionBlock(2500, 270));
        qBlocks.add(new QuestionBlock(3000, 230));
        qBlocks.add(new QuestionBlock(3400, 250));

        pipes = new ArrayList<>();
        pipes.add(new Pipe(450, GROUND_Y - 80, 50, 80));
        pipes.add(new Pipe(950, GROUND_Y - 60, 50, 60));
        pipes.add(new Pipe(1500, GROUND_Y - 80, 50, 80));
        pipes.add(new Pipe(2050, GROUND_Y - 60, 50, 60));
        pipes.add(new Pipe(2800, GROUND_Y - 80, 50, 80));
        pipes.add(new Pipe(3200, GROUND_Y - 100, 50, 100));
        pipes.add(new Pipe(3700, GROUND_Y - 80, 50, 80));

        particles = new ArrayList<>();
        floatingTexts = new ArrayList<>();

        clouds = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            clouds.add(new Cloud(100 + i * 350, 40 + (int)(Math.random() * 80), 0.3 + Math.random() * 0.4));
        }

        hills = new ArrayList<>();
        hills.add(new Hill(0, 0.6)); hills.add(new Hill(600, 0.8)); hills.add(new Hill(1300, 0.5));
        hills.add(new Hill(2000, 0.7)); hills.add(new Hill(2800, 0.9)); hills.add(new Hill(3500, 0.6));

        bushes = new ArrayList<>();
        bushes.add(new Bush(100)); bushes.add(new Bush(500)); bushes.add(new Bush(900));
        bushes.add(new Bush(1400)); bushes.add(new Bush(1900)); bushes.add(new Bush(2400));
        bushes.add(new Bush(3000)); bushes.add(new Bush(3500));
    }

    // ─── Game Loop ──────────────────────────────────────────────────────────
    public void startGame() {
        timer = new javax.swing.Timer(TICK_MS, e -> {
            frameCount++;
            update();
            repaint();
        });
        timer.start();
    }

    void update() {
        if (state == State.TITLE) {
            titleBlink++;
            return;
        }
        if (state != State.PLAYING) return;

        // Player input
        double accel = 0.6;
        double maxSpeed = 5.5;
        double friction = 0.82;

        if (keysDown.contains(KeyEvent.VK_LEFT) || keysDown.contains(KeyEvent.VK_A)) {
            player.vx -= accel;
            player.facingRight = false;
        }
        if (keysDown.contains(KeyEvent.VK_RIGHT) || keysDown.contains(KeyEvent.VK_D)) {
            player.vx += accel;
            player.facingRight = true;
        }

        // Friction
        if (!keysDown.contains(KeyEvent.VK_LEFT) && !keysDown.contains(KeyEvent.VK_A) &&
            !keysDown.contains(KeyEvent.VK_RIGHT) && !keysDown.contains(KeyEvent.VK_D)) {
            player.vx *= friction;
            if (Math.abs(player.vx) < 0.3) player.vx = 0;
        }

        // Clamp speed
        player.vx = Math.max(-maxSpeed, Math.min(maxSpeed, player.vx));

        // Jump
        if ((keysDown.contains(KeyEvent.VK_SPACE) || keysDown.contains(KeyEvent.VK_UP) ||
             keysDown.contains(KeyEvent.VK_W)) && player.onGround) {
            player.vy = -13.5;
            player.onGround = false;
            player.jumping = true;
            playJumpSound();
        }

        // Gravity
        player.vy += GRAVITY;
        if (player.vy > MAX_FALL) player.vy = MAX_FALL;

        // Move X
        player.x += player.vx;

        // Collision with pipes (X axis)
        for (Pipe p : pipes) {
            if (player.getBounds().intersects(p.getBounds())) {
                if (player.vx > 0) player.x = p.x - player.w;
                else if (player.vx < 0) player.x = p.x + p.w;
                player.vx = 0;
            }
        }

        // Move Y
        player.y += player.vy;
        player.onGround = false;

        // Ground collision
        if (player.y + player.h >= GROUND_Y) {
            player.y = GROUND_Y - player.h;
            player.vy = 0;
            player.onGround = true;
            player.jumping = false;
        }

        // Platform collision
        for (Platform p : platforms) {
            Rectangle pRect = new Rectangle(p.x, p.y, p.w, p.h);
            Rectangle playerRect = player.getBounds();
            if (playerRect.intersects(pRect) && player.vy >= 0) {
                if (player.y + player.h - player.vy <= p.y + 8) {
                    player.y = p.y - player.h;
                    player.vy = 0;
                    player.onGround = true;
                    player.jumping = false;
                }
            }
        }

        // Pipe top collision
        for (Pipe p : pipes) {
            Rectangle pipeRect = p.getBounds();
            Rectangle playerRect = player.getBounds();
            if (playerRect.intersects(pipeRect) && player.vy >= 0) {
                if (player.y + player.h - player.vy <= p.y + 8) {
                    player.y = p.y - player.h;
                    player.vy = 0;
                    player.onGround = true;
                    player.jumping = false;
                }
            }
        }

        // Question blocks (hit from below)
        for (QuestionBlock qb : qBlocks) {
            if (!qb.hit && player.getBounds().intersects(qb.getBounds()) && player.vy < 0) {
                if (player.y <= qb.y + qb.h) {
                    qb.hit = true;
                    qb.hitAnim = 10;
                    score += 100;
                    coinsCollected++;
                    spawnCoinParticles(qb.x + qb.w / 2, qb.y);
                    addFloatingText("+100", qb.x, qb.y - 20, Color.YELLOW);
                    playCoinSound();
                }
            }
        }

        // Coins
        for (Coin c : coins) {
            if (!c.taken) {
                double dx = (player.x + player.w/2) - c.x;
                double dy = (player.y + player.h/2) - c.y;
                if (Math.abs(dx) < 28 && Math.abs(dy) < 28) {
                    c.taken = true;
                    score += 10;
                    coinsCollected++;
                    spawnCoinParticles((int)c.x, (int)c.y);
                    addFloatingText("+10", c.x, c.y - 15, Color.YELLOW);
                    playCoinSound();
                }
            }
        }

        // Enemies
        for (Enemy e : enemies) {
            if (!e.alive) continue;
            e.x += e.speed;
            if (e.x < e.minX || e.x > e.maxX) e.speed *= -1;

            Rectangle eRect = e.getBounds();
            Rectangle pRect = player.getBounds();
            if (pRect.intersects(eRect)) {
                if (player.vy > 0 && player.y + player.h - 8 < e.y + e.h / 2) {
                    // Stomp
                    e.alive = false;
                    e.deathAnim = 15;
                    score += 50;
                    enemiesDefeated++;
                    player.vy = -10;
                    spawnEnemyParticles((int)(e.x + e.w / 2), (int)(e.y + e.h / 2));
                    addFloatingText("+50", e.x, e.y - 15, new Color(180, 80, 255));
                    playStompSound();
                } else {
                    // Hurt
                    lives--;
                    player.vx = 0; player.vy = -8;
                    if (lives <= 0) {
                        state = State.GAME_OVER;
                    } else {
                        player.x = Math.max(80, player.x - 200);
                        player.y = GROUND_Y - player.h - 50;
                        player.invincible = 90;
                    }
                }
            }
        }

        // Invincibility frames
        if (player.invincible > 0) player.invincible--;

        // Win condition
        if (player.x > levelLength - 200) {
            win = true;
            state = State.LEVEL_COMPLETE;
        }

        // Fell off
        if (player.y > H + 50) {
            lives--;
            if (lives <= 0) {
                state = State.GAME_OVER;
            } else {
                player.x = Math.max(80, cameraX + 80);
                player.y = 100;
                player.vy = 0;
                player.vx = 0;
            }
        }

        // Camera
        double targetCam = player.x - 350;
        targetCam = Math.max(0, Math.min(targetCam, levelLength - W));
        cameraX += (targetCam - cameraX) * 0.1;

        // Particles
        particles.removeIf(p -> { p.update(); return p.life <= 0; });
        floatingTexts.removeIf(ft -> { ft.update(); return ft.life <= 0; });

        // Update question block animations
        for (QuestionBlock qb : qBlocks) {
            if (qb.hitAnim > 0) qb.hitAnim--;
        }
        for (Enemy e : enemies) {
            if (e.deathAnim > 0) e.deathAnim--;
        }
    }

    // ─── Drawing ────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        switch (state) {
            case TITLE: drawTitle(g2); break;
            case PLAYING: drawGame(g2); break;
            case GAME_OVER: drawGame(g2); drawGameOver(g2); break;
            case LEVEL_COMPLETE: drawGame(g2); drawLevelComplete(g2); break;
        }
    }

    void drawTitle(Graphics2D g) {
        // Sky
        GradientPaint sky = new GradientPaint(0, 0, new Color(92, 148, 252), 0, H, new Color(180, 220, 255));
        g.setPaint(sky);
        g.fillRect(0, 0, W, H);

        // Clouds
        for (Cloud c : clouds) drawCloud(g, (int)c.x, (int)c.y, c.scale);

        // Ground
        g.setColor(new Color(34, 139, 34));
        g.fillRect(0, GROUND_Y, W, H - GROUND_Y);
        g.setColor(new Color(46, 160, 46));
        g.fillRect(0, GROUND_Y, W, 6);

        // Title
        g.setFont(new Font("Arial", Font.BOLD, 60));
        g.setColor(new Color(180, 0, 0));
        drawOutlinedText(g, "SUPER MARIO", W/2, 150, new Color(220, 30, 30), Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        drawOutlinedText(g, "ADVENTURE", W/2, 210, new Color(220, 160, 0), Color.WHITE);

        g.setFont(new Font("Arial", Font.BOLD, 18));
        drawOutlinedText(g, "ENHANCED EDITION", W/2, 250, new Color(255, 200, 50), new Color(100, 60, 0));

        // Mario on title screen
        drawMario(g, W/2 - 25, 300, 50, 50, true, false, 0);

        // Blinking prompt
        if (titleBlink % 60 < 40) {
            g.setFont(new Font("Arial", Font.BOLD, 22));
            g.setColor(Color.WHITE);
            drawOutlinedText(g, "PRESS ENTER TO START", W/2, 420, Color.WHITE, new Color(50, 50, 150));
        }

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(Color.WHITE);
        g.drawString("Arrow Keys / WASD: Move & Jump  |  Space: Jump  |  R: Restart", 180, 490);

        // Mini goombas
        int gx1 = W/2 - 120, gx2 = W/2 + 80;
        drawGoomba(g, gx1, 360, 40, 40, true);
        drawGoomba(g, gx2, 360, 40, 40, false);
    }

    void drawGame(Graphics2D g) {
        int cx = (int) cameraX;

        // Sky gradient
        GradientPaint sky = new GradientPaint(0, 0, new Color(92, 148, 252), 0, H, new Color(180, 220, 255));
        g.setPaint(sky);
        g.fillRect(0, 0, W, H);

        // Clouds (parallax)
        for (Cloud c : clouds) {
            int sx = (int)(c.x - cx * c.parallax);
            drawCloud(g, sx, (int)c.y, c.scale);
        }

        // Hills (parallax)
        for (Hill h : hills) {
            int sx = (int)(h.x - cx * 0.4);
            drawHill(g, sx, GROUND_Y, h.scale);
        }

        // Bushes (parallax)
        for (Bush b : bushes) {
            int sx = (int)(b.x - cx * 0.6);
            drawBush(g, sx, GROUND_Y - 20);
        }

        // Ground
        g.setColor(new Color(34, 139, 34));
        g.fillRect(0, GROUND_Y, W, H - GROUND_Y);
        // Ground top line
        g.setColor(new Color(46, 180, 46));
        g.fillRect(0, GROUND_Y, W, 5);
        // Ground pattern
        g.setColor(new Color(28, 120, 28));
        for (int gx = -cx % 40; gx < W; gx += 40) {
            g.fillRect(gx, GROUND_Y + 5, 20, 15);
            g.fillRect(gx + 20, GROUND_Y + 20, 20, 15);
        }
        // Dirt layer
        g.setColor(new Color(139, 90, 43));
        g.fillRect(0, GROUND_Y + 40, W, H - GROUND_Y - 40);

        // Pipes
        for (Pipe p : pipes) drawPipe(g, p.x - cx, p.y, p.w, p.h);

        // Platforms
        for (Platform p : platforms) drawPlatform(g, p.x - cx, p.y, p.w, p.h, p instanceof StairBlock);

        // Question blocks
        for (QuestionBlock qb : qBlocks) drawQuestionBlock(g, qb.x - cx, qb.y + (qb.hitAnim > 0 ? -4 : 0), qb.w, qb.h, qb.hit);

        // Coins
        for (Coin c : coins) {
            if (!c.taken) drawCoin(g, (int)(c.x - cx), (int)c.y, frameCount);
        }

        // Enemies
        for (Enemy e : enemies) {
            if (e.alive) {
                drawGoomba(g, (int)(e.x - cx), (int)e.y, (int)e.w, (int)e.h, e.speed > 0);
            } else if (e.deathAnim > 0) {
                drawGoombaSquished(g, (int)(e.x - cx), (int)(e.y + e.h - 12), (int)e.w, 12);
            }
        }

        // Player
        if (player.invincible <= 0 || frameCount % 4 < 2) {
            drawMario(g, (int)(player.x - cx), (int)player.y, (int)player.w, (int)player.h,
                      player.facingRight, player.jumping, frameCount);
        }

        // Particles
        for (Particle p : particles) {
            g.setColor(p.color);
            g.fillOval((int)(p.x - cx - p.size/2), (int)(p.y - p.size/2), p.size, p.size);
        }

        // Floating texts
        for (FloatingText ft : floatingTexts) {
            g.setFont(new Font("Arial", Font.BOLD, 16));
            g.setColor(ft.color);
            g.drawString(ft.text, (int)(ft.x - cx), (int)ft.y);
        }

        // Flag at end
        int flagX = levelLength - 130 - cx;
        if (flagX > -50 && flagX < W + 50) {
            // Flag pole
            g.setColor(new Color(120, 120, 120));
            g.fillRect(flagX + 5, GROUND_Y - 160, 6, 160);
            // Flag ball
            g.setColor(new Color(60, 60, 60));
            g.fillOval(flagX + 1, GROUND_Y - 168, 14, 14);
            // Flag
            g.setColor(new Color(220, 30, 30));
            int[] fx = {flagX + 11, flagX + 55, flagX + 11};
            int[] fy = {GROUND_Y - 155, GROUND_Y - 140, GROUND_Y - 125};
            g.fillPolygon(fx, fy, 3);
            // Star on flag
            g.setColor(Color.YELLOW);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.drawString("\u2605", flagX + 22, GROUND_Y - 135);
        }

        // HUD
        drawHUD(g);
    }

    void drawHUD(Graphics2D g) {
        // HUD background
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(10, 8, 300, 55, 10, 10);

        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(Color.WHITE);

        // Score
        g.drawString("SCORE", 20, 30);
        g.setColor(Color.YELLOW);
        g.drawString(String.format("%06d", score), 90, 30);

        // Coins
        g.setColor(Color.YELLOW);
        g.fillOval(20, 36, 14, 14);
        g.setColor(new Color(200, 160, 0));
        g.fillOval(22, 38, 10, 10);
        g.setColor(Color.WHITE);
        g.drawString("x" + coinsCollected, 40, 50);

        // Lives (hearts)
        g.setColor(Color.RED);
        for (int i = 0; i < lives; i++) {
            drawHeart(g, 130 + i * 22, 43, 8);
        }

        // Level progress bar
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(210, 40, 90, 8, 4, 4);
        double progress = Math.min(1.0, player.x / (levelLength - 200));
        g.setColor(new Color(50, 200, 50));
        g.fillRoundRect(210, 40, (int)(90 * progress), 8, 4, 4);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("PROGRESS", 225, 38);
    }

    void drawHeart(Graphics2D g, int x, int y, int s) {
        g.fillOval(x - s/2, y - s, s, s);
        g.fillOval(x + s/2 - s, y - s, s, s);
        int[] hx = {x - s, x, x + s};
        int[] hy = {y - s/2, y + s/2, y - s/2};
        g.fillPolygon(hx, hy, 3);
    }

    void drawGameOver(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, W, H);

        g.setFont(new Font("Arial", Font.BOLD, 56));
        drawOutlinedText(g, "GAME OVER", W/2, 200, new Color(220, 30, 30), Color.WHITE);

        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.setColor(Color.WHITE);
        g.drawString("Final Score: " + score, W/2 - 80, 260);
        g.drawString("Coins: " + coinsCollected + "  |  Enemies: " + enemiesDefeated, W/2 - 160, 300);

        if (frameCount % 60 < 40) {
            g.setFont(new Font("Arial", Font.BOLD, 20));
            drawOutlinedText(g, "PRESS R TO RESTART", W/2, 380, Color.WHITE, new Color(100, 0, 0));
        }
    }

    void drawLevelComplete(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRect(0, 0, W, H);

        g.setFont(new Font("Arial", Font.BOLD, 52));
        drawOutlinedText(g, "LEVEL COMPLETE!", W/2, 160, new Color(50, 220, 50), Color.WHITE);

        // Firework particles on complete
        if (frameCount % 8 == 0) {
            int fx = 200 + (int)(Math.random() * 600);
            int fy = 100 + (int)(Math.random() * 150);
            Color fc = new Color((int)(Math.random()*255), (int)(Math.random()*255), (int)(Math.random()*255));
            for (int i = 0; i < 12; i++) {
                double angle = (Math.PI * 2 / 12) * i;
                particles.add(new Particle(fx + cameraX, fy, Math.cos(angle)*3, Math.sin(angle)*3, fc, 30 + (int)(Math.random()*20), 4));
            }
        }

        g.setFont(new Font("Arial", Font.BOLD, 22));
        g.setColor(Color.WHITE);
        g.drawString("Score: " + score, W/2 - 60, 230);
        g.drawString("Coins Collected: " + coinsCollected, W/2 - 90, 270);
        g.drawString("Enemies Defeated: " + enemiesDefeated, W/2 - 100, 310);

        // Star rating
        int stars = coinsCollected >= 20 ? 3 : coinsCollected >= 12 ? 2 : 1;
        g.setFont(new Font("Arial", Font.BOLD, 36));
        g.setColor(Color.YELLOW);
        String starStr = "";
        for (int i = 0; i < 3; i++) starStr += (i < stars ? "\u2605 " : "\u2606 ");
        g.drawString(starStr, W/2 - 55, 370);

        if (frameCount % 60 < 40) {
            g.setFont(new Font("Arial", Font.BOLD, 18));
            g.setColor(Color.WHITE);
            g.drawString("PRESS R TO PLAY AGAIN", W/2 - 100, 430);
        }
    }

    // ─── Sprite Drawing ────────────────────────────────────────────────────
    void drawMario(Graphics2D g, int x, int y, int w, int h, boolean right, boolean jumping, int frame) {
        int f = (frame / 6) % 3;

        // Hat
        g.setColor(new Color(220, 30, 30));
        g.fillRect(x + (right ? 6 : 4), y + 2, w - 10, 12);
        g.fillRect(x + (right ? 2 : 8), y + 6, w - 4, 4);

        // Face
        g.setColor(new Color(255, 200, 140));
        g.fillRect(x + 8, y + 14, w - 16, 12);

        // Eyes
        g.setColor(Color.BLACK);
        int eyeX = right ? x + w - 18 : x + 12;
        g.fillRect(eyeX, y + 16, 4, 4);

        // Mustache
        g.setColor(new Color(100, 50, 0));
        g.fillRect(x + 10, y + 22, w - 20, 3);

        // Body (overalls)
        g.setColor(new Color(30, 80, 220));
        g.fillRect(x + 6, y + 26, w - 12, 14);

        // Belt
        g.setColor(Color.BLACK);
        g.fillRect(x + 10, y + 28, w - 20, 3);

        // Button
        g.setColor(Color.YELLOW);
        g.fillRect(x + (right ? w - 16 : 12), y + 28, 3, 3);

        // Hands
        g.setColor(new Color(255, 200, 140));
        if (jumping) {
            g.fillRect(x + 2, y + 24, 6, 6);
            g.fillRect(x + w - 8, y + 24, 6, 6);
        } else if (f == 1) {
            g.fillRect(x + (right ? w - 4 : -2), y + 28, 6, 6);
            g.fillRect(x + (right ? -2 : w - 4), y + 32, 6, 6);
        } else {
            g.fillRect(x + 2, y + 30, 6, 6);
            g.fillRect(x + w - 8, y + 30, 6, 6);
        }

        // Legs
        g.setColor(new Color(30, 80, 220));
        if (jumping) {
            g.fillRect(x + 8, y + 40, 8, 8);
            g.fillRect(x + w - 16, y + 40, 8, 8);
        } else {
            int legOff = f == 1 ? 3 : 0;
            g.fillRect(x + 8 + (right ? legOff : -legOff), y + 40, 8, 8);
            g.fillRect(x + w - 16 + (right ? -legOff : legOff), y + 40, 8, 8);
        }

        // Shoes
        g.setColor(new Color(130, 60, 20));
        if (jumping) {
            g.fillRect(x + 6, y + 46, 10, 4);
            g.fillRect(x + w - 16, y + 46, 10, 4);
        } else {
            int shoeOff = f == 1 ? 3 : 0;
            g.fillRect(x + 6 + (right ? shoeOff : -shoeOff), y + 46, 10, 4);
            g.fillRect(x + w - 16 + (right ? -shoeOff : shoeOff), y + 46, 10, 4);
        }

        // M on hat
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 9));
        g.drawString("M", x + (right ? w - 18 : 10), y + 13);
    }

    void drawGoomba(Graphics2D g, int x, int y, int w, int h, boolean facingRight) {
        // Body
        g.setColor(new Color(160, 90, 40));
        g.fillOval(x + 2, y, w - 4, h * 2 / 3);
        g.setColor(new Color(130, 70, 30));
        g.fillRect(x + 4, y + h * 2 / 3 - 4, w - 8, h / 3 + 4);

        // Feet
        g.setColor(new Color(80, 40, 10));
        int fOff = (frameCount / 8) % 2 == 0 ? 2 : -2;
        g.fillRect(x + 4 + fOff, y + h - 6, 12, 6);
        g.fillRect(x + w - 16 - fOff, y + h - 6, 12, 6);

        // Eyes (white with angry brows)
        g.setColor(Color.WHITE);
        g.fillOval(x + 8, y + 10, 10, 10);
        g.fillOval(x + w - 18, y + 10, 10, 10);
        // Pupils
        g.setColor(Color.BLACK);
        g.fillOval(x + (facingRight ? 14 : 10), y + 13, 4, 5);
        g.fillOval(x + (facingRight ? w - 14 : w - 18), y + 13, 4, 5);
        // Angry brows
        g.setColor(new Color(80, 30, 0));
        g.fillRect(x + 6, y + 8, 12, 3);
        g.fillRect(x + w - 18, y + 8, 12, 3);

        // Mouth
        g.setColor(Color.BLACK);
        g.fillRect(x + w/2 - 5, y + 24, 10, 3);
    }

    void drawGoombaSquished(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(160, 90, 40));
        g.fillOval(x, y, w, h);
        g.setColor(Color.BLACK);
        g.drawLine(x + 8, y + 4, x + 14, y + 6);
        g.drawLine(x + w - 14, y + 4, x + w - 8, y + 6);
    }

    void drawCoin(Graphics2D g, int x, int y, int frame) {
        int squeeze = (int)(Math.abs(Math.sin(frame * 0.08)) * 8);
        int cw = 8 + squeeze;
        int ch = 16;

        g.setColor(new Color(255, 215, 0));
        g.fillOval(x - cw/2, y - ch/2, cw, ch);
        g.setColor(new Color(255, 240, 80));
        g.fillOval(x - cw/2 + 2, y - ch/2 + 2, cw - 4, ch - 4);
        g.setColor(new Color(200, 170, 0));
        g.setFont(new Font("Arial", Font.BOLD, 10));
        if (cw > 10) g.drawString("$", x - 3, y + 4);
    }

    void drawPlatform(Graphics2D g, int x, int y, int w, int h, boolean isStair) {
        if (isStair) {
            g.setColor(new Color(160, 120, 60));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(130, 90, 40));
            g.drawRect(x, y, w, h);
            g.drawLine(x + w/2, y, x + w/2, y + h);
            g.drawLine(x, y + h/2, x + w, y + h/2);
        } else {
            // Brick pattern
            g.setColor(new Color(180, 80, 30));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(150, 60, 20));
            for (int bx = 0; bx < w; bx += 20) {
                g.drawLine(x + bx, y, x + bx, y + h);
            }
            g.drawLine(x, y + h/2, x + w, y + h/2);
            // Top highlight
            g.setColor(new Color(200, 100, 40));
            g.fillRect(x, y, w, 3);
        }
    }

    void drawQuestionBlock(Graphics2D g, int x, int y, int w, int h, boolean hit) {
        if (hit) {
            g.setColor(new Color(140, 100, 50));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(100, 70, 30));
            g.drawRect(x, y, w, h);
        } else {
            // Animated question block
            g.setColor(new Color(255, 200, 50));
            g.fillRect(x, y, w, h);
            // Border
            g.setColor(new Color(200, 150, 0));
            g.drawRect(x, y, w, h);
            g.drawRect(x + 2, y + 2, w - 4, h - 4);
            // Question mark
            g.setColor(new Color(140, 60, 0));
            g.setFont(new Font("Arial", Font.BOLD, 22));
            int bounce = (int)(Math.sin(frameCount * 0.1) * 2);
            g.drawString("?", x + w/2 - 6, y + h/2 + 8 + bounce);
            // Shine
            g.setColor(new Color(255, 255, 200, 120));
            g.fillRect(x + 4, y + 4, 8, 4);
        }
    }

    void drawPipe(Graphics2D g, int x, int y, int w, int h) {
        // Pipe body
        g.setColor(new Color(30, 160, 30));
        g.fillRect(x + 4, y + 20, w - 8, h - 20);
        // Pipe lip
        g.setColor(new Color(40, 190, 40));
        g.fillRect(x, y, w, 22);
        // Highlights
        g.setColor(new Color(60, 220, 60));
        g.fillRect(x + 2, y + 2, 6, 18);
        g.fillRect(x + 6, y + 22, 4, h - 24);
        // Shadow
        g.setColor(new Color(20, 120, 20));
        g.fillRect(x + w - 8, y + 22, 4, h - 24);
        g.fillRect(x + w - 6, y + 2, 4, 18);
        // Dark border
        g.setColor(new Color(15, 90, 15));
        g.drawRect(x, y, w, 22);
        g.drawRect(x + 4, y + 20, w - 8, h - 20);
    }

    void drawCloud(Graphics2D g, int x, int y, double scale) {
        int s = (int)(scale * 40);
        g.setColor(new Color(255, 255, 255, 200));
        g.fillOval(x, y, s, s * 3 / 4);
        g.fillOval(x + s * 3/4, y - s/4, s, s);
        g.fillOval(x + s * 3/2, y, s * 3/4, s * 2/3);
        g.fillOval(x + s/4, y + s/6, s * 3/2, s / 2);
    }

    void drawHill(Graphics2D g, int x, int groundY, double scale) {
        int w = (int)(200 * scale);
        int h = (int)(100 * scale);
        g.setColor(new Color(34, 150, 34));
        g.fillOval(x, groundY - h, w, h * 2);
        g.setColor(new Color(44, 170, 44));
        g.fillOval(x + 10, groundY - h + 5, w - 20, h * 2 - 15);
    }

    void drawBush(Graphics2D g, int x, int y) {
        g.setColor(new Color(34, 160, 34));
        g.fillOval(x, y, 40, 30);
        g.fillOval(x + 25, y - 5, 35, 35);
        g.fillOval(x + 50, y, 40, 30);
        g.setColor(new Color(44, 180, 44));
        g.fillOval(x + 5, y + 3, 30, 22);
        g.fillOval(x + 30, y - 2, 25, 25);
        g.fillOval(x + 55, y + 3, 30, 22);
    }

    void drawOutlinedText(Graphics2D g, String text, int x, int y, Color fill, Color outline) {
        g.setColor(outline);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                g.drawString(text, x + dx, y + dy);
            }
        }
        g.setColor(fill);
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        g.drawString(text, x - tw/2, y);
    }

    // ─── Particles & Effects ────────────────────────────────────────────────
    void spawnCoinParticles(int x, int y) {
        for (int i = 0; i < 8; i++) {
            particles.add(new Particle(x, y,
                (Math.random() - 0.5) * 5, -2 - Math.random() * 4,
                Color.YELLOW, 25 + (int)(Math.random() * 15), 3 + (int)(Math.random() * 3)));
        }
    }

    void spawnEnemyParticles(int x, int y) {
        for (int i = 0; i < 10; i++) {
            particles.add(new Particle(x, y,
                (Math.random() - 0.5) * 6, -3 - Math.random() * 5,
                new Color(160, 90, 40), 20 + (int)(Math.random() * 15), 3 + (int)(Math.random() * 2)));
        }
    }

    void addFloatingText(String text, double x, double y, Color color) {
        floatingTexts.add(new FloatingText(text, x, y, color));
    }

    // ─── Sound ──────────────────────────────────────────────────────────────
    void playCoinSound() {
        if (!soundEnabled) return;
        try {
            playTone(880, 80);
            Thread.sleep(60);
            playTone(1100, 80);
        } catch (Exception e) {}
    }

    void playJumpSound() {
        if (!soundEnabled) return;
        try {
            playTone(400, 60);
        } catch (Exception e) {}
    }

    void playStompSound() {
        if (!soundEnabled) return;
        try {
            playTone(200, 80);
        } catch (Exception e) {}
    }

    void playTone(int freq, int duration) {
        try {
            float sampleRate = 8000f;
            byte[] buf = new byte[(int)(sampleRate * duration / 1000)];
            for (int i = 0; i < buf.length; i++) {
                double t = i / sampleRate;
                buf[i] = (byte)(Math.sin(2 * Math.PI * freq * t) * 60);
            }
            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            SourceDataLine sdl = AudioSystem.getSourceDataLine(format);
            sdl.open(format);
            sdl.start();
            sdl.write(buf, 0, buf.length);
            sdl.drain();
            sdl.close();
        } catch (Exception e) {}
    }

    // ─── KeyListener ────────────────────────────────────────────────────────
    @Override public void keyTyped(KeyEvent e) {}

    @Override public void keyPressed(KeyEvent e) {
        keysDown.add(e.getKeyCode());
        if (state == State.TITLE && e.getKeyCode() == KeyEvent.VK_ENTER) {
            state = State.PLAYING;
        }
        if ((state == State.GAME_OVER || state == State.LEVEL_COMPLETE) && e.getKeyCode() == KeyEvent.VK_R) {
            initLevel();
            state = State.PLAYING;
        }
    }

    @Override public void keyReleased(KeyEvent e) {
        keysDown.remove(e.getKeyCode());
    }

    // ─── Inner Classes ─────────────────────────────────────────────────────
    static class Player {
        double x, y, w = 44, h = 50;
        double vx, vy;
        boolean onGround, facingRight = true, jumping;
        int invincible = 0;

        Player(double x, double y) { this.x = x; this.y = y; }
        Rectangle getBounds() { return new Rectangle((int)x, (int)y, (int)w, (int)h); }
    }

    static class Platform {
        int x, y, w, h;
        Platform(int x, int y, int w, int h) { this.x=x; this.y=y; this.w=w; this.h=h; }
    }

    static class StairBlock extends Platform {
        StairBlock(int x, int y, int w, int h) { super(x, y, w, h); }
    }

    static class Coin {
        double x, y; boolean taken;
        Coin(double x, double y) { this.x=x; this.y=y; }
    }

    static class Enemy {
        double x, y, w=42, h=42;
        double speed, minX, maxX;
        boolean alive = true;
        int deathAnim = 0;
        Enemy(double x, double y, double minX, double maxX, double speed) {
            this.x=x; this.y=y; this.minX=minX; this.maxX=maxX; this.speed=speed;
        }
        Rectangle getBounds() { return new Rectangle((int)x, (int)y, (int)w, (int)h); }
    }

    static class QuestionBlock {
        int x, y, w=38, h=38;
        boolean hit = false;
        int hitAnim = 0;
        QuestionBlock(int x, int y) { this.x=x; this.y=y; }
        Rectangle getBounds() { return new Rectangle(x, y, w, h); }
    }

    static class Pipe {
        int x, y, w, h;
        Pipe(int x, int y, int w, int h) { this.x=x; this.y=y; this.w=w; this.h=h; }
        Rectangle getBounds() { return new Rectangle(x, y, w, h); }
    }

    static class Particle {
        double x, y, vx, vy;
        Color color;
        int life, size;
        Particle(double x, double y, double vx, double vy, Color color, int life, int size) {
            this.x=x; this.y=y; this.vx=vx; this.vy=vy; this.color=color; this.life=life; this.size=size;
        }
        void update() { x+=vx; y+=vy; vy+=0.15; life--; }
    }

    static class FloatingText {
        String text; double x, y; Color color; int life = 40;
        FloatingText(String text, double x, double y, Color color) {
            this.text=text; this.x=x; this.y=y; this.color=color;
        }
        void update() { y -= 1.2; life--; }
    }

    static class Cloud {
        double x, y, scale, parallax;
        Cloud(double x, double y, double parallax) { this.x=x; this.y=y; this.scale=1.0; this.parallax=parallax; }
    }

    static class Hill {
        int x; double scale;
        Hill(int x, double scale) { this.x=x; this.scale=scale; }
    }

    static class Bush {
        int x;
        Bush(int x) { this.x=x; }
    }
}