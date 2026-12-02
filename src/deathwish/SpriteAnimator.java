package deathwish;

import java.awt.image.BufferedImage;

public class SpriteAnimator {
    private BufferedImage[] currentFrames = new BufferedImage[0];
    private String currentStateKey = "";
    private int currentFrameIndex;
    private int frameTickCounter;
    private int ticksPerFrame = 6;
    private boolean looping = true;
    private boolean finished;

    public void setAnimation(String stateKey, BufferedImage[] frames, int ticksPerFrame, boolean looping) {
        BufferedImage[] safeFrames = (frames != null) ? frames : new BufferedImage[0];
        if (stateKey != null && stateKey.equals(this.currentStateKey)) {
            this.currentFrames = safeFrames;
            this.ticksPerFrame = Math.max(1, ticksPerFrame);
            this.looping = looping;
            return;
        }

        this.currentStateKey = (stateKey != null) ? stateKey : "";
        this.currentFrames = safeFrames;
        this.ticksPerFrame = Math.max(1, ticksPerFrame);
        this.looping = looping;
        this.currentFrameIndex = 0;
        this.frameTickCounter = 0;
        this.finished = false;
    }

    public void update() {
        if (currentFrames.length <= 1 || finished) {
            return;
        }

        frameTickCounter++;
        if (frameTickCounter >= ticksPerFrame) {
            frameTickCounter = 0;
            if (currentFrameIndex + 1 < currentFrames.length) {
                currentFrameIndex++;
            } else if (looping) {
                currentFrameIndex = 0;
            } else {
                finished = true;
            }
        }
    }

    public BufferedImage getCurrentFrame() {
        if (currentFrames.length == 0) {
            return null;
        }
        int safeIndex = Math.min(currentFrameIndex, currentFrames.length - 1);
        return currentFrames[safeIndex];
    }

    public boolean isFinished() {
        return finished;
    }

    public void reset() {
        currentFrameIndex = 0;
        frameTickCounter = 0;
        finished = false;
    }
}
