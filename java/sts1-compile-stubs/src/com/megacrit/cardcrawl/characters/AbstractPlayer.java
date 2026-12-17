package com.megacrit.cardcrawl.characters;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.screens.stats.CharStat;

public class AbstractPlayer {
    public enum PlayerClass {
        IRONCLAD, THE_SILENT, DEFECT, WATCHER
    }

    public PlayerClass chosenClass = PlayerClass.IRONCLAD;
    public CardGroup hand = new CardGroup();
    public AbstractCard hoveredCard;
    public AbstractCard toHover;
    public boolean isDraggingCard;
    public boolean isHoveringDropZone;
    public boolean inSingleTargetMode;
    private AbstractMonster hoveredMonster;
    private int touchscreenInspectCount;

    public CharStat getCharStat() { return new CharStat(); }
    public void releaseCard() {}
    private boolean clickAndDragCards() { return false; }
    private void playCard() {}
    public void updateInput() {}
    private void updateSingleTargetInput() {}
}
