package com.megacrit.cardcrawl.screens;

public class DisplayOption implements Comparable<DisplayOption> {
    public int width;
    public int height;
    public String aspectRatio = "  ";

    public DisplayOption(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public DisplayOption(int width, int height, boolean showAspectRatio) {
        this.width = width;
        this.height = height;
    }

    public String uiString() {
        return width + " x " + height + aspectRatio;
    }

    @Override
    public int compareTo(DisplayOption other) {
        if (this.width != other.width) {
            return Integer.compare(this.width, other.width);
        }
        return Integer.compare(this.height, other.height);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof DisplayOption)) return false;
        DisplayOption d = (DisplayOption) o;
        return d.width == width && d.height == height;
    }
}
