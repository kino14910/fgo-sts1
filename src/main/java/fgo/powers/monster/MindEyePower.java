package fgo.powers.monster;

import static fgo.FGOMod.makeID;

import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.PowerStrings;

import fgo.powers.BasePower;

/**
 * 心眼：每当玩家打出攻击牌时，Emiya 获得 3 点护盾。
 */
public class MindEyePower extends BasePower {
    public static final String POWER_ID = makeID(MindEyePower.class.getSimpleName());
    public static final PowerStrings powerStrings = CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
    private static final int BLOCK_AMOUNT = 3;

    public MindEyePower(AbstractCreature owner, int amount) {
        super(POWER_ID, PowerType.BUFF, false, owner, amount, "ElementaryPower");
    }

    @Override
    public void updateDescription() {
        this.description = String.format(DESCRIPTIONS[0], amount, BLOCK_AMOUNT);
    }

    /** Called by Emiya's SpirePatch when the player plays an attack card. */
    public void onPlayerPlayAttackCard() {
        flash();
        addToBot(new GainBlockAction(owner, owner, BLOCK_AMOUNT));
    }
}
