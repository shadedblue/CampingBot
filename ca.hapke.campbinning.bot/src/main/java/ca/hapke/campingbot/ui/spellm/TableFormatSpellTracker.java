package ca.hapke.campingbot.ui.spellm;

import ca.hapke.campingbot.ui.CampingTableFormat;
import ca.odell.glazedlists.gui.AdvancedTableFormat;

/**
 * @author Nathan Hapke
 */
public class TableFormatSpellTracker extends CampingTableFormat implements AdvancedTableFormat<SpellTracker> {
	
	public TableFormatSpellTracker() {
		super(new String[] { "C-ID", "Nickname", "First", "HP", "BP", "Afflictions" }, new int[] { 50, 100, 100, 50, 50, 50 });
	}
	
	@Override
	public Object getColumnValue(SpellTracker st, int column) {
		switch (column) {
			case 0:
				return st.getUser().getCampingId();
			case 1:
				return st.getUser().getNickname();
			case 2:
				return st.getUser().getFirstname();
			case 3:
				return st.getHp();
			case 4:
				return st.getBp();
			case 5:
				return st.getAfflictions().size();
		}
		return "";
	}
	
	@Override
	public Class<?> getColumnClass(int column) {
		switch (column) {
			case 0:
				return Long.class;
			case 3:
			case 4:
			case 5:
				return Integer.class;
			case 1:
			case 2:
				return String.class;
		}
		throw new IllegalStateException();
	}
}
