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
		int oldBP = bp;
		int targetPower = 26 + (int) (Math.random() * 8);
		int resultPower = Math.min(targetPower, bp);
		bp -= resultPower;
		lastCastTime = System.currentTimeMillis();
		support.firePropertyChange("bp", oldBP, bp);
		return resultPower;
	}
	
	public void takeDamage(int damage, SpellAffliction affliction) {
		int oldHP = hp;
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
		return hp;
	}
	
	public int getBp() {
		return bp;
	}
	
	public CampingUser getUser() {
		return user;
	}
	
	public List<SpellAffliction> getAfflictions() {
		return afflictions;
	}
}
