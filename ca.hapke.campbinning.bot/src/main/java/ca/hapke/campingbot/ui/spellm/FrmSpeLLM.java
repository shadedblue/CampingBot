package ca.hapke.campingbot.ui.spellm;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.BevelBorder;
import javax.swing.border.EmptyBorder;

import ca.hapke.campingbot.commands.spell.SpeLLMCommand;
import ca.odell.glazedlists.TransformedList;
import ca.odell.glazedlists.swing.DefaultEventTableModel;
import ca.odell.glazedlists.swing.GlazedListsSwing;

public class FrmSpeLLM extends JFrame {
	
	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private JTable tblUsers;
	private SpeLLMCommand spellmCommand;
	private TransformedList<SpellTracker, SpellTracker> proxyUsers;
	private JScrollPane sclUsers;
	
	/**
	 * Create the frame.
	 */
	public FrmSpeLLM(SpeLLMCommand spellmCommand) {
		this.spellmCommand = spellmCommand;
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setBounds(100, 100, 679, 609);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		contentPane.setLayout(null);
		
		JLabel lblNewLabel = new JLabel("User Monitoring");
		lblNewLabel.setBounds(6, 6, 212, 30);
		contentPane.add(lblNewLabel);
		TableFormatSpellTracker trackerFormat = new TableFormatSpellTracker();
		proxyUsers = GlazedListsSwing.swingThreadProxyList(spellmCommand.getTrackers());
		DefaultEventTableModel<SpellTracker> userModel = new DefaultEventTableModel<>(proxyUsers, trackerFormat);
		sclUsers = new JScrollPane();
		sclUsers.setBorder(new BevelBorder(BevelBorder.LOWERED, null, null, null, null));
		sclUsers.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sclUsers.setBounds(6, 48, 312, 507);
		contentPane.add(sclUsers);
		tblUsers = new JTable(userModel);
		sclUsers.setViewportView(tblUsers);
		
		trackerFormat.setTableWidths(tblUsers.getColumnModel());
	}
}
