package ca.hapke.campingbot.ui.spellm;

import java.util.List;

import ca.hapke.campingbot.users.CampingUser;
import ca.hapke.campingbot.util.glazedlists.ProvidesSupport;
import ca.odell.glazedlists.BasicEventList;

/**
 * @author Nathan Hapke
 */
public class SpellTracker extends ProvidesSupport {
	public static final int FULL_HP = 420;
	public static final int FULL_BP = 69;
	public static final int HP_REGENERATION_DELAY = 30; // seconds per HP
	public static final int BP_REGENERATION_DELAY = 15; // seconds per BP
	private final CampingUser user;
	
	private int hp = FULL_HP;
	private int bp = FULL_BP;
	private long lastHitTime = -1;
	private long lastCastTime = -1;
	
	private List<SpellAffliction> afflictions = new BasicEventList<>();
	
	public SpellTracker(CampingUser user) {
		this.user = user;
	}
	
	public int getCastPower() {
		int oldBP = getBp();
		int targetPower = 26 + (int) (Math.random() * 8);
		int resultPower = Math.min(targetPower, bp);
		bp -= resultPower;
		lastCastTime = System.currentTimeMillis();
		support.firePropertyChange("bp", oldBP, bp);
		return resultPower;
	}
	
	public void takeDamage(int damage, SpellAffliction affliction) {
		int oldHP = getHp();
		hp -= damage;
		lastHitTime = System.currentTimeMillis();
		
		support.firePropertyChange("hp", oldHP, hp);
		if (affliction != null) {
			int oldQty = afflictions.size();
			afflictions.add(affliction);
			int newQty = afflictions.size();
			support.firePropertyChange("afflictions", oldQty, newQty);
		}
	}
	
	public int getHp() {
		if (lastHitTime >= 0 && hp < FULL_HP) {
			long intervalMillis = HP_REGENERATION_DELAY * 1000L;
			long regenerated = (System.currentTimeMillis() - lastHitTime) / intervalMillis;
			if (regenerated > 0) {
				int oldHP = hp;
				hp = (int) Math.min(FULL_HP, (long) hp + regenerated);
				lastHitTime += regenerated * intervalMillis;
				support.firePropertyChange("hp", oldHP, hp);
			}
		}
		return hp;
	}
	
	public int getBp() {
		if (lastCastTime >= 0 && bp < FULL_BP) {
			long intervalMillis = BP_REGENERATION_DELAY * 1000L;
			long regenerated = (System.currentTimeMillis() - lastCastTime) / intervalMillis;
			if (regenerated > 0) {
				int oldBP = bp;
				bp = (int) Math.min(FULL_BP, (long) bp + regenerated);
				lastCastTime += regenerated * intervalMillis;
				support.firePropertyChange("bp", oldBP, bp);
			}
		}
		return bp;
	}
	
	public CampingUser getUser() {
		return user;
	}
	
	public List<SpellAffliction> getAfflictions() {
		return afflictions;
	}
}
