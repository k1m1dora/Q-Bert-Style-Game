package finalproject_clidoro;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.*;

public class finalproject_clidoro extends JFrame {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    public finalproject_clidoro() {
        setTitle("Duck Pyramid Animation - finalproject_clidoro");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        AnimationPanel panel = new AnimationPanel();
        add(panel);
        pack();
        
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public static void main(String[] args) {
        // Ensure UI is created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new finalproject_clidoro());
    }
}

/**
 * AnimationPanel handles the rendering loop and high-level scene management.
 */
class AnimationPanel extends JPanel {
    private static final int FPS = 60;
    private static final int TIMER_DELAY = 1000 / FPS;
    
    // Configuration Constants
    private static final int BLOCK_SIZE = 40;
    private static final int ROWS = 8;
    private static final Point TOP_CENTER_PT = new Point(400, 120); // Centered vertically better
    
    // Pre-created Colors and Paints for performance
    private static final Color BG_TOP = new Color(10, 10, 40);
    private static final Color BG_BOTTOM = new Color(40, 20, 80);
    private static final Color GROUND_COLOR = new Color(30, 20, 50);
    private static final Color MOON_COLOR = new Color(255, 255, 200, 200);

    private List<Block> blocks = new ArrayList<>();
    private Duck duck;
    private List<EnemyCube> enemies = new ArrayList<>();
    private Timer timer;
    private long startTime;
    private boolean gameOver = false;
    private boolean gameWon = false;
    private int gameStartGracePeriod = 60; // 1 second grace period at start
    private int enemySpawnTimer = 0;
    private int enemySpawnInterval = 600; // Spawn new enemy every 10 seconds
    private int maxEnemies = 3;
    private int winAnimationFrame = 0; // For win screen animation

    public AnimationPanel() {
        setPreferredSize(new Dimension(finalproject_clidoro.WIDTH, finalproject_clidoro.HEIGHT));
        setFocusable(true);
        requestFocusInWindow();
        initPyramid();
        resetGame();
        
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_R) {
                    resetGame();
                    return;
                }

                if (gameOver || gameWon) return;
                
                // Q*bert style: 4 diagonal directions
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:
                        duck.jump(-1, -1, AnimationPanel.this); // UP-LEFT (toward top-left)
                        break;
                    case KeyEvent.VK_RIGHT:
                        duck.jump(-1, 0, AnimationPanel.this);  // UP-RIGHT (toward top-right)
                        break;
                    case KeyEvent.VK_LEFT:
                        duck.jump(1, 0, AnimationPanel.this);   // DOWN-LEFT (toward bottom-left)
                        break;
                    case KeyEvent.VK_DOWN:
                        duck.jump(1, 1, AnimationPanel.this);   // DOWN-RIGHT (toward bottom-right)
                        break;
                }
            }
        });

        startTime = System.currentTimeMillis();
        timer = new Timer(TIMER_DELAY, e -> update());
        timer.start();
    }

    private void resetGame() {
        gameOver = false;
        gameWon = false;
        gameStartGracePeriod = 60;
        enemySpawnTimer = 0;
        winAnimationFrame = 0;
        for (Block b : blocks) b.reset();
        duck = new Duck(blocks.get(0)); // Start at top (0,0)
        
        // Start with NO enemies - first one spawns after 3 seconds
        enemies.clear();
        enemySpawnInterval = 180; // First spawn at 3 seconds
        
        startTime = System.currentTimeMillis();
    }

    private void initPyramid() {
        blocks.clear();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c <= r; c++) {
                // Calculate center based on row and column
                // Horizontal offset is (c - r/2.0) * BLOCK_SIZE
                // Vertical offset is r * (BLOCK_SIZE * 0.75) for a tighter isometric look if desired,
                // but we'll stick to full BLOCK_SIZE as per formula.
                double centerX = TOP_CENTER_PT.x + (c - r / 2.0) * BLOCK_SIZE;
                double centerY = TOP_CENTER_PT.y + (r * BLOCK_SIZE);
                blocks.add(new Block((int)centerX - BLOCK_SIZE/2, (int)centerY - BLOCK_SIZE/2, r, c));
            }
        }
    }

    public Block getBlockAt(int row, int col) {
        for (Block b : blocks) {
            if (b.getRow() == row && b.getCol() == col) {
                return b;
            }
        }
        return null;
    }

    private void update() {
        if (!gameOver && !gameWon) {
            if (gameStartGracePeriod > 0) gameStartGracePeriod--;
            
            duck.update(this);
            
            // Update all enemies
            for (EnemyCube enemy : enemies) {
                enemy.update(this);
            }
            
            // Spawn new enemies over time (up to max)
            if (enemies.size() < maxEnemies) {
                enemySpawnTimer++;
                if (enemySpawnTimer >= enemySpawnInterval) {
                    enemySpawnTimer = 0;
                    int speedLevel = enemies.size() + 1; // Each new enemy is faster
                    enemies.add(new EnemyCube(blocks.get(0), speedLevel));
                    // After first enemy, use regular 10-second interval
                    if (enemies.size() == 1) {
                        enemySpawnInterval = 600; // 10 seconds for subsequent spawns
                    }
                }
            }
            
            // Check collisions (after grace period)
            if (duck.isFallenOff()) {
                gameOver = true;
            } else if (gameStartGracePeriod <= 0) {
                // Check collision with any enemy (if enemies exist)
                if (!duck.isJumping()) {
                    for (EnemyCube enemy : enemies) {
                        if (!enemy.isJumping() && duck.getCurrentBlock() == enemy.getCurrentBlock()) {
                            gameOver = true;
                            break;
                        }
                    }
                }
                checkWinCondition();
            }
        }
        
        // Animate win/lose screens
        if (gameOver || gameWon) {
            winAnimationFrame++;
        }
        
        repaint();
    }

    public List<Block> getBlocks() { return blocks; }

    private void checkWinCondition() {
        boolean allActivated = true;
        for (Block b : blocks) {
            if (!b.isLanded()) {
                allActivated = false;
                break;
            }
        }
        if (allActivated) {
            gameWon = true;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        
        // Quality settings
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // 1. Draw Background
        GradientPaint bgGradient = new GradientPaint(0, 0, BG_TOP, 0, getHeight(), BG_BOTTOM);
        g2d.setPaint(bgGradient);
        g2d.fillRect(0, 0, getWidth(), getHeight());

        // Simple starfield (static)
        g2d.setColor(Color.WHITE);
        Random starRand = new Random(42); // Consistent stars
        for (int i = 0; i < 50; i++) {
            int x = starRand.nextInt(getWidth());
            int y = starRand.nextInt(400);
            int size = starRand.nextInt(3);
            g2d.fillOval(x, y, size, size);
        }

        // Draw Moon
        g2d.setColor(MOON_COLOR);
        g2d.fillOval(600, 80, 80, 80);

        // Draw Ground
        g2d.setColor(GROUND_COLOR);
        g2d.fillRect(0, 450, getWidth(), 150);

        // 2. Draw Pyramid Blocks
        for (Block block : blocks) {
            block.draw(g2d);
        }

        // 3. Draw Enemies and Duck (includes shadows)
        for (EnemyCube enemy : enemies) {
            enemy.draw(g2d);
        }
        duck.draw(g2d);

        // HUD and Hints
        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        g2d.setColor(new Color(255, 255, 255, 100));
        g2d.drawString("Duration: " + elapsed + "s | Enemies: " + enemies.size(), 20, 30);
        g2d.drawString("Arrow Keys: UP=↖ RIGHT=↗ LEFT=↙ DOWN=↘ | R=Restart", 20, 50);

        if (gameOver || gameWon) {
            // Semi-transparent overlay
            g2d.setColor(new Color(0, 0, 0, 150));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            
            if (gameWon) {
                // VICTORY SCREEN - CELEBRATION MODE!
                
                // Draw animated confetti/particles
                Random confettiRand = new Random(42);
                for (int i = 0; i < 100; i++) {
                    int x = confettiRand.nextInt(getWidth());
                    int y = (confettiRand.nextInt(getHeight()) + winAnimationFrame * 3) % getHeight();
                    int size = confettiRand.nextInt(8) + 4;
                    
                    // Rainbow colors
                    Color[] colors = {
                        new Color(255, 100, 100),
                        new Color(100, 255, 100),
                        new Color(100, 100, 255),
                        new Color(255, 255, 100),
                        new Color(255, 100, 255),
                        new Color(100, 255, 255)
                    };
                    g2d.setColor(colors[i % colors.length]);
                    g2d.fillOval(x, y, size, size);
                }
                
                // Bouncing/scaling text animation
                double scale = 1.0 + Math.sin(winAnimationFrame * 0.1) * 0.15;
                int centerX = getWidth() / 2;
                int centerY = getHeight() / 2;
                
                AffineTransform oldTransform = g2d.getTransform();
                g2d.translate(centerX, centerY - 40);
                g2d.scale(scale, scale);
                
                // Draw "YOU WIN!" with glow effect
                Font winFont = new Font("Arial", Font.BOLD, 60);
                g2d.setFont(winFont);
                
                // Glow layers
                for (int i = 8; i > 0; i--) {
                    g2d.setColor(new Color(255, 215, 0, 30));
                    String msg = "YOU WIN!";
                    int w = g2d.getFontMetrics().stringWidth(msg);
                    g2d.drawString(msg, -w/2 - i, i);
                    g2d.drawString(msg, -w/2 + i, i);
                    g2d.drawString(msg, -w/2, i - i);
                    g2d.drawString(msg, -w/2, i + i);
                }
                
                // Main text with gradient effect
                g2d.setColor(new Color(255, 215, 0)); // Gold
                String mainMsg = "YOU WIN!";
                int mainW = g2d.getFontMetrics().stringWidth(mainMsg);
                g2d.drawString(mainMsg, -mainW/2, 0);
                
                g2d.setTransform(oldTransform);
                
                // Victory stars animation
                for (int i = 0; i < 5; i++) {
                    double angle = (winAnimationFrame * 0.05) + (i * Math.PI * 2 / 5);
                    int starX = centerX + (int)(Math.cos(angle) * 150);
                    int starY = (centerY - 40) + (int)(Math.sin(angle) * 80);
                    drawStar(g2d, starX, starY, 15, new Color(255, 255, 100));
                }
                
                // Completion stats
                g2d.setFont(new Font("Arial", Font.BOLD, 24));
                g2d.setColor(new Color(100, 255, 100));
                long winTime = (System.currentTimeMillis() - startTime) / 1000;
                String stats = "Time: " + winTime + "s | All Blocks Activated!";
                int statsW = g2d.getFontMetrics().stringWidth(stats);
                g2d.drawString(stats, (getWidth() - statsW) / 2, centerY + 30);
                
                // Restart hint with pulsing
                int alpha = (int)(128 + Math.sin(winAnimationFrame * 0.15) * 127);
                g2d.setFont(new Font("Arial", Font.PLAIN, 20));
                g2d.setColor(new Color(255, 255, 255, alpha));
                String hint = "Press R to Play Again";
                int hintW = g2d.getFontMetrics().stringWidth(hint);
                g2d.drawString(hint, (getWidth() - hintW) / 2, centerY + 80);
                
            } else {
                // GAME OVER SCREEN
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 40));
                
                String msg = "GAME OVER!";
                int w = g2d.getFontMetrics().stringWidth(msg);
                g2d.drawString(msg, (getWidth() - w) / 2, getHeight() / 2);
                
                g2d.setFont(new Font("Arial", Font.PLAIN, 20));
                String hint = "Press R to Restart";
                int hw = g2d.getFontMetrics().stringWidth(hint);
                g2d.drawString(hint, (getWidth() - hw) / 2, getHeight() / 2 + 40);
            }
        }
    }
    
    // Helper method to draw a star
    private void drawStar(Graphics2D g2d, int cx, int cy, int radius, Color color) {
        int[] xPoints = new int[10];
        int[] yPoints = new int[10];
        
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 2 + (i * Math.PI / 5);
            int r = (i % 2 == 0) ? radius : radius / 2;
            xPoints[i] = cx + (int)(r * Math.cos(angle));
            yPoints[i] = cy - (int)(r * Math.sin(angle));
        }
        
        g2d.setColor(color);
        g2d.fillPolygon(xPoints, yPoints, 10);
    }
}

/**
 * Block represents a square unit in the pyramid.
 */
class Block {
    private int x, y;
    private int row, col;
    private boolean landedOn = false;
    
    private static final Color COLOR_DEFAULT = new Color(80, 80, 220);
    private static final Color COLOR_LANDED = new Color(255, 120, 50);
    private static final Color COLOR_BORDER = new Color(200, 200, 255, 150);

    public Block(int x, int y, int row, int col) {
        this.x = x;
        this.y = y;
        this.row = row;
        this.col = col;
    }

    public void setLanded(boolean landed) {
        this.landedOn = landed;
    }

    public void reset() {
        landedOn = false;
    }

    public boolean isLanded() {
        return landedOn;
    }

    public int getCenterX() { return x + 20; }
    public int getCenterY() { return y + 20; }
    public int getRow() { return row; }
    public int getCol() { return col; }

    public void draw(Graphics2D g2d) {
        Color baseColor = landedOn ? COLOR_LANDED : COLOR_DEFAULT;
        
        // Draw 3D side effect
        g2d.setColor(baseColor.darker());
        g2d.fillRect(x + 4, y + 4, 40, 40);

        // Draw face
        g2d.setColor(baseColor);
        g2d.fillRect(x, y, 40, 40);
        
        // Draw highlights
        g2d.setColor(COLOR_BORDER);
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRect(x, y, 40, 40);
        
        // Internal detail
        g2d.setColor(new Color(255, 255, 255, 30));
        g2d.drawLine(x + 2, y + 2, x + 38, y + 2);
        g2d.drawLine(x + 2, y + 2, x + 2, y + 38);
    }
}

/**
 * Duck handles character movement logic and character-specific rendering.
 */
class Duck {
    private double currentX, currentY;
    private Block currentBlock;
    private Block targetBlock;
    
    private double jumpProgress = 0;
    private boolean isJumping = false;
    private boolean isFalling = false;
    private double fallX, fallY;
    
    private static final double JUMP_SPEED = 0.04; 
    private static final double JUMP_HEIGHT = 50.0;

    public Duck(Block startBlock) {
        this.currentBlock = startBlock;
        this.currentX = startBlock.getCenterX();
        this.currentY = startBlock.getCenterY();
        startBlock.setLanded(true);
    }

    public void jump(int dr, int dc, AnimationPanel panel) {
        if (isJumping || isFalling) return;

        int nextRow = currentBlock.getRow() + dr;
        int nextCol = currentBlock.getCol() + dc;
        
        Block found = panel.getBlockAt(nextRow, nextCol);
        
        if (found != null) {
            targetBlock = found;
            isJumping = true;
            jumpProgress = 0;
        } else {
            // Fall off logic - calculate destination based on jump direction
            isFalling = true;
            isJumping = true;
            jumpProgress = 0;
            
            // Movement deltas for falls:
            // The layout formula for centerX is: TOP_CENTER_PT.x + (col - row / 2.0) * 40
            // We want the fall to land roughly one block distance away.
            double deltaX = 0;
            double deltaY = 0;
            
            if (dr == -1) { // Upward move
                deltaY = -40; // Roughly one block height up
                // (c-1, r-1) -> col-1, row-1. New X offset = (c-1 - (r-1)/2.0) = c - r/2 - 0.5. Delta = -20.
                // (c, r-1)   -> col, row-1.   New X offset = (c - (r-1)/2.0) = c - r/2 + 0.5. Delta = +20.
                deltaX = (dc == -1) ? -20 : 20;
            } else { // Downward move
                deltaY = 40; // Roughly one block height down
                // (c, r+1)   -> col, row+1.   New X offset = (c - (r+1)/2.0) = c - r/2 - 0.5. Delta = -20.
                // (c+1, r+1) -> col+1, row+1. New X offset = (c+1 - (r+1)/2.0) = c - r/2 + 0.5. Delta = +20.
                deltaX = (dc == 0) ? -20 : 20;
            }
            
            // Multiply by 2 for a more pronounced "falling into the abyss" effect
            fallX = currentX + deltaX * 2;
            fallY = currentY + deltaY * 2;
        }
    }

    public boolean isJumping() {
        return isJumping;
    }

    public boolean isFallenOff() {
        return isFalling && !isJumping;
    }

    public Block getCurrentBlock() {
        return currentBlock;
    }

    public void update(AnimationPanel panel) {
        if (isJumping) {
            jumpProgress += JUMP_SPEED;
            if (jumpProgress >= 1.0) {
                jumpProgress = 0;
                isJumping = false;
                
                if (!isFalling) {
                    currentBlock = targetBlock;
                    currentBlock.setLanded(true);
                    currentX = currentBlock.getCenterX();
                    currentY = currentBlock.getCenterY();
                } else {
                    currentX = fallX;
                    currentY = fallY;
                }
            } else {
                // Parabolic Interpolation
                double startX = currentBlock.getCenterX();
                double startY = currentBlock.getCenterY();
                double endX = isFalling ? fallX : targetBlock.getCenterX();
                double endY = isFalling ? fallY : targetBlock.getCenterY();
                
                currentX = startX + (endX - startX) * jumpProgress;
                double linearY = startY + (endY - startY) * jumpProgress;
                currentY = linearY - JUMP_HEIGHT * Math.sin(Math.PI * jumpProgress);
            }
        }
    }

    public void draw(Graphics2D g2d) {
        // Calculate ground position for shadow
        double groundY;
        if (isJumping) {
            double startY = currentBlock.getCenterY();
            double endY = isFalling ? fallY : targetBlock.getCenterY();
            groundY = startY + (endY - startY) * jumpProgress;
        } else {
            groundY = currentBlock.getCenterY();
        }

        // Shadow scaling
        double heightOffset = groundY - currentY;
        double shadowScale = Math.max(0.0, 1.0 - (heightOffset / 100.0));
        
        AffineTransform old = g2d.getTransform();

        // 1. Draw Shadow (only if not completely fallen)
        if (!isFalling || isJumping) {
            g2d.setColor(new Color(0, 0, 0, 80));
            g2d.fill(new Ellipse2D.Double(currentX - 15 * shadowScale, groundY + 12, 30 * shadowScale, 8 * shadowScale));
        }

        // 2. Prepare Duck Animation Properties
        double scaleX = 1.0;
        double scaleY = 1.0;
        double rotation = 0;

        if (isJumping) {
            double stretch = Math.sin(Math.PI * jumpProgress) * 0.3;
            scaleY = 1.0 + stretch;
            scaleX = 1.0 - stretch * 0.5;
            rotation = Math.sin(Math.PI * 2 * jumpProgress) * 0.15;
        }

        // 3. Draw Duck Body Parts
        g2d.translate(currentX, currentY);
        g2d.rotate(rotation);
        g2d.scale(scaleX, scaleY);

        g2d.setColor(Color.YELLOW);
        g2d.fillRoundRect(-15, -25, 30, 25, 10, 10);
        g2d.fillOval(-10, -38, 22, 20);
        g2d.setColor(Color.ORANGE);
        g2d.fillRect(8, -30, 10, 6);
        g2d.setColor(Color.BLACK);
        g2d.fillRect(4, -33, 3, 3);
        g2d.setColor(new Color(255, 255, 180));
        g2d.fillArc(-12, -18, 16, 12, 0, 180);

        g2d.setTransform(old);
    }
}

/**
 * EnemyCube moves automatically down the pyramid and triggers game over on collision.
 */
class EnemyCube {
    private double currentX, currentY;
    private Block currentBlock;
    private Block targetBlock;
    
    private double jumpProgress = 0;
    private boolean isJumping = false;
    private int aiPause;
    private final Random rand = new Random();
    private int speedLevel; // Higher = faster
    
    private static final double BASE_JUMP_SPEED = 0.025; 
    private static final double JUMP_HEIGHT = 40.0;
    private static final Color CUBE_COLOR = new Color(200, 50, 50);

    public EnemyCube(Block startBlock, int speedLevel) {
        this.currentBlock = startBlock;
        this.currentX = startBlock.getCenterX();
        this.currentY = startBlock.getCenterY();
        this.speedLevel = speedLevel;
        // Faster enemies have shorter pauses
        this.aiPause = Math.max(60, 180 - (speedLevel - 1) * 40);
    }

    public Block getCurrentBlock() { return currentBlock; }
    public boolean isJumping() { return isJumping; }
    
    private double getJumpSpeed() {
        return BASE_JUMP_SPEED + (speedLevel - 1) * 0.01; // Each level adds 0.01 speed
    }

    public void update(AnimationPanel panel) {
        if (isJumping) {
            jumpProgress += getJumpSpeed();
            if (jumpProgress >= 1.0) {
                jumpProgress = 0;
                isJumping = false;
                currentBlock = targetBlock;
                currentX = currentBlock.getCenterX();
                currentY = currentBlock.getCenterY();
                // Shorter pause for faster enemies
                aiPause = Math.max(20, 40 - (speedLevel - 1) * 5) + rand.nextInt(20);
            } else {
                double startX = currentBlock.getCenterX();
                double startY = currentBlock.getCenterY();
                double endX = targetBlock.getCenterX();
                double endY = targetBlock.getCenterY();
                currentX = startX + (endX - startX) * jumpProgress;
                double linearY = startY + (endY - startY) * jumpProgress;
                currentY = linearY - JUMP_HEIGHT * Math.sin(Math.PI * jumpProgress);
            }
        } else {
            if (aiPause > 0) {
                aiPause--;
            } else {
                // If at bottom, reset to top (like Q*bert enemies respawn)
                if (currentBlock.getRow() >= 7) {
                    currentBlock = panel.getBlockAt(0, 0);
                    currentX = currentBlock.getCenterX();
                    currentY = currentBlock.getCenterY();
                    aiPause = Math.max(40, 60 - speedLevel * 5);
                } else {
                    // Randomly jump down-left or down-right (chasing down pyramid)
                    int dr = 1;
                    int dc = rand.nextBoolean() ? 0 : 1;
                    Block found = panel.getBlockAt(currentBlock.getRow() + dr, currentBlock.getCol() + dc);
                    if (found != null) {
                        targetBlock = found;
                        isJumping = true;
                        jumpProgress = 0;
                    }
                }
            }
        }
    }

    public void draw(Graphics2D g2d) {
        double groundY = isJumping ? 
            currentBlock.getCenterY() + (targetBlock.getCenterY() - currentBlock.getCenterY()) * jumpProgress : 
            currentBlock.getCenterY();

        double shadowScale = Math.max(0.3, 1.0 - ((groundY - currentY) / 100.0));
        
        AffineTransform old = g2d.getTransform();

        // Shadow
        g2d.setColor(new Color(0, 0, 0, 60));
        g2d.fill(new Ellipse2D.Double(currentX - 12 * shadowScale, groundY + 12, 24 * shadowScale, 6 * shadowScale));

        // Cube Body
        g2d.translate(currentX, currentY);
        if (isJumping) {
            double rot = Math.sin(Math.PI * jumpProgress) * 0.2;
            g2d.rotate(rot);
        }

        // Draw a simple 3D cube look
        g2d.setColor(CUBE_COLOR.darker());
        g2d.fillRect(-12, -24, 24, 24);
        g2d.setColor(CUBE_COLOR);
        g2d.fillRect(-15, -27, 24, 24);
        
        g2d.setColor(Color.WHITE);
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRect(-15, -27, 24, 24);

        g2d.setTransform(old);
    }
}
