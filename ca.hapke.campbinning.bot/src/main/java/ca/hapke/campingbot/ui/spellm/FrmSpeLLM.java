package ca.hapke.campingbot.ui.spellm;

import java.awt.Color;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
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
	private TransformedList<SpellTracker, SpellTracker> proxyUsers;
	private JScrollPane sclUsers;
	private JTable tblAfflictions;
	private JScrollPane sclAfflictions;
	private TransformedList<SpellAffliction, SpellAffliction> proxyAfflictions;
	private JLabel lblIncomingTokens;
	
	/**
	 * Create the frame.
	 */
	public FrmSpeLLM(SpeLLMCommand spellmCommand) {
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setBounds(100, 100, 1226, 847);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		contentPane.setLayout(null);
		
		JLabel lblUsers = new JLabel("User Monitoring");
		lblUsers.setBounds(6, 6, 212, 30);
		contentPane.add(lblUsers);
		
		TableFormatSpellTracker trackerFormat = new TableFormatSpellTracker();
		proxyUsers = GlazedListsSwing.swingThreadProxyList(spellmCommand.getTrackers());
		DefaultEventTableModel<SpellTracker> userModel = new DefaultEventTableModel<>(proxyUsers, trackerFormat);
		
		TableFormatSpellAffliction afflictionFormat = new TableFormatSpellAffliction();
		proxyAfflictions = GlazedListsSwing.swingThreadProxyList(spellmCommand.getAfflictions());
		DefaultEventTableModel<SpellAffliction> afflictionModel = new DefaultEventTableModel<>(proxyAfflictions, afflictionFormat);
		
		sclUsers = new JScrollPane();
		sclUsers.setBorder(new BevelBorder(BevelBorder.LOWERED, null, null, null, null));
		sclUsers.setBounds(6, 48, 312, 282);
		contentPane.add(sclUsers);
		tblUsers = new JTable(userModel);
		sclUsers.setViewportView(tblUsers);
		
		JLabel lblUpcoming = new JLabel("Upcoming Afflictions");
		lblUpcoming.setBounds(6, 342, 220, 30);
		contentPane.add(lblUpcoming);
		
		sclAfflictions = new JScrollPane();
		sclAfflictions.setBorder(new BevelBorder(BevelBorder.LOWERED, null, null, null, null));
		sclAfflictions.setBounds(6, 384, 312, 429);
		contentPane.add(sclAfflictions);
		
		tblAfflictions = new JTable(afflictionModel);
		sclAfflictions.setViewportView(tblAfflictions);
		
		lblIncomingTokens = new JLabel("Incoming Tokens");
		lblIncomingTokens.setBounds(340, 6, 186, 30);
		contentPane.add(lblIncomingTokens);
		
		JScrollPane sclIncoming = new JScrollPane();
		sclIncoming.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
		sclIncoming.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sclIncoming.setBounds(339, 49, 865, 764);
		contentPane.add(sclIncoming);
		
		JTextArea txtIncoming = new JTextArea();
		txtIncoming.setLineWrap(true);
		sclIncoming.setViewportView(txtIncoming);
		
		JLabel lblGenerating = new JLabel("Inactive");
		lblGenerating.setForeground(new Color(165, 42, 42));
		lblGenerating.setHorizontalAlignment(SwingConstants.TRAILING);
		lblGenerating.setBounds(538, 6, 121, 30);
		contentPane.add(lblGenerating);
		
		trackerFormat.setTableWidths(tblUsers.getColumnModel());
		
		Thread poller = new Thread(() -> {
			try {
				while (!Thread.currentThread().isInterrupted()) {
					Thread.sleep(100);
					boolean generating = spellmCommand.isGenerating();
					String thinking = generating ? spellmCommand.getThinking() : null;
					SwingUtilities.invokeLater(() -> {
						if (!isDisplayable())
							return;
						lblGenerating
								.setText(generating ? "<html>Active<br />" + spellmCommand.getThinkingTokenCount() + " tokens</html>" : "Inactive");
						lblGenerating.setForeground(generating ? Color.GREEN : new Color(165, 42, 42));
						if (generating && !thinking.equals(txtIncoming.getText())) {
							txtIncoming.setText(thinking);
							txtIncoming.setCaretPosition(txtIncoming.getDocument().getLength());
						}
					});
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}, "SpeLLM-UI-Poller");
		poller.setDaemon(true);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosed(WindowEvent e) {
				poller.interrupt();
			}
		});
		poller.start();
	}
}
