package fgo.powers.monster;

import static fgo.FGOMod.makeID;

import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.PowerStrings;

import fgo.powers.BasePower;

/**
 * 固有结界·无限剑制：玩家每打出一张攻击牌，结束回合时受到 2 点伤害。
 */
public class UnlimitedBladeWorksPower extends BasePower {
    public static final String POWER_ID = makeID(UnlimitedBladeWorksPower.class.getSimpleName());
    public static final PowerStrings powerStrings = CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
    private int attackCardsPlayed = 0;

    public UnlimitedBladeWorksPower(AbstractCreature owner, int damagePerCard) {
        super(POWER_ID, PowerType.BUFF, false, owner, damagePerCard);
    }

    @Override
    public void updateDescription() {
        this.description = String.format(DESCRIPTIONS[0], amount);
    }

    /** Called by Emiya's SpirePatch when the player plays an attack card. */
    public void onPlayerPlayAttackCard() {
        flash();
        attackCardsPlayed++;
    }

    @Override
    public void atEndOfRound() {
        if (attackCardsPlayed > 0) {
            int totalDmg = attackCardsPlayed * amount;
            addToBot(new DamageAction(
                AbstractDungeon.player,
                new DamageInfo(owner, totalDmg, DamageInfo.DamageType.THORNS)));
            attackCardsPlayed = 0;
        }
    }
}
