package ca.hapke.campingbot.ui.spellm;

import ca.hapke.campingbot.ui.CampingTableFormat;
import ca.odell.glazedlists.gui.AdvancedTableFormat;

/**
 * @author Nathan Hapke
 */
public class TableFormatSpellAffliction extends CampingTableFormat implements AdvancedTableFormat<SpellAffliction> {
	
	public TableFormatSpellAffliction() {
		super(new String[] { "Body Part", "Affliction" }, new int[] { 50, 150 });
	}
	
	@Override
	public Object getColumnValue(SpellAffliction sa, int column) {
		switch (column) {
			case 0:
				return sa.bodyPart();
			case 1:
				return sa.affliction();
		}
		return null;
	}
	
	@Override
	public Class<?> getColumnClass(int column) {
		switch (column) {
			case 0:
			case 1:
				return String.class;
		}
		throw new IllegalStateException();
	}
}
