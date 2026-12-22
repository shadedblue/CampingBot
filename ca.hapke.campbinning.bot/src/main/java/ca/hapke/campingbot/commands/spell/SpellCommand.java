package ca.hapke.campingbot.commands.spell;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;

import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import ca.hapke.calendaring.monitor.CalendarMonitor;
import ca.hapke.calendaring.timing.ByCalendar;
import ca.hapke.calendaring.timing.TimesProvider;
import ca.hapke.campingbot.BotChoicePriority;
import ca.hapke.campingbot.CampingBot;
import ca.hapke.campingbot.api.IStatus;
import ca.hapke.campingbot.category.CategoriedItems;
import ca.hapke.campingbot.category.CategoriedStringsPersisted;
import ca.hapke.campingbot.category.HasCategories;
import ca.hapke.campingbot.channels.CampingChat;
import ca.hapke.campingbot.channels.CampingChatManager;
import ca.hapke.campingbot.commands.api.AbstractCommand;
import ca.hapke.campingbot.commands.api.BotCommandIds;
import ca.hapke.campingbot.commands.api.ResponseCommandType;
import ca.hapke.campingbot.commands.api.SlashCommand;
import ca.hapke.campingbot.commands.api.SlashCommandType;
import ca.hapke.campingbot.response.CommandResult;
import ca.hapke.campingbot.response.TextCommandResult;
import ca.hapke.campingbot.response.fragments.MentionFragment;
import ca.hapke.campingbot.response.fragments.ResultFragment;
import ca.hapke.campingbot.response.fragments.TextFragment;
import ca.hapke.campingbot.response.fragments.TextStyle;
import ca.hapke.campingbot.users.CampingUser;
import ca.hapke.campingbot.util.StringUtil;

/**
 * @author Nathan Hapke
 */
public class SpellCommand extends SlashCommand implements HasCategories<String> {
	
	private final SpeLLMCommand speLLMCommand;
	
	public static final String SPELL = "Spell";
	private static final String PACK_CATEGORY = "pack";
	public static final String ADJECTIVE_CATEGORY = "adjective";
	public static final String EXCLAMATION_CATEGORY = "exclamation";
	public static final String ITEM_CATEGORY = "item";
	
	public static final SlashCommandType SlashSpellCommand = new SlashCommandType(SPELL, "spell", BotCommandIds.SPELL | BotCommandIds.USE);
	public static final ResponseCommandType SpellDipshitCommand = new ResponseCommandType("SpellDipshit",
			BotCommandIds.SPELL | BotCommandIds.FAILURE);
	
	private static final SlashCommandType[] SLASH_COMMANDS = new SlashCommandType[] { SlashSpellCommand };
	
	private static final TextFragment CASTS_THE = new TextFragment(" casts the ");
	private static final TextFragment OF = new TextFragment(" of ");
	private static final TextFragment ON = new TextFragment(" on ");
	private static final TextFragment AND_YELLS = new TextFragment(" and yells \"");
	private static final TextFragment END_QUOTE = new TextFragment("\"");
	
	private final CampingBot bot;
	
	private SpellPacks packs = new SpellPacks();
	private SpellCastingManager castManager;
	
	private CategoriedItems<String> categories;
	
	public SpellCommand(CampingBot bot) {
		this.bot = bot;
		bot.addStatusUpdate(new IStatus() {
			@Override
			public void statusOnline(int attemptNumber) {
			}
			
			@Override
			public void statusOffline() {
			}
			
			@Override
			public void statusMeProvided(CampingUser me) {
				castManager.setMe(me);
			}
			
			@Override
			public void connectFailed(int attemptNumber, TelegramApiException e) {
			}
		});
		speLLMCommand = new SpeLLMCommand(bot);
		castManager = new SpellCastingManager(bot, speLLMCommand);
		CalendarMonitor.getInstance().add(castManager);
		
		categories = new CategoriedStringsPersisted(SPELL, PACK_CATEGORY, ADJECTIVE_CATEGORY);
		List<String> genres = categories.getListView(PACK_CATEGORY);
		for (String genre : genres) {
			packs.get(genre, true);
		}
	}
	
	@Override
	public CommandResult respondToSlashCommand(SlashCommandType command, Message message, Long chatId, CampingUser campingFromUser) {
		CampingUser targetUser = bot.findTarget(message, false, true, BotChoicePriority.Last);
		SpellResult result;
		if (targetUser == null) {
			result = new SpellResult(campingFromUser, targetUser, SpellFailure.NoVictim);
		} else if (targetUser == bot.getMeCamping()) {
			result = new SpellResult(campingFromUser, targetUser, SpellFailure.CastAtBot);
		} else {
			result = new SpellResult(campingFromUser, targetUser, cast(campingFromUser, targetUser, message));
		}
		
		CampingChat chat = CampingChatManager.getInstance(bot).get(chatId);
//		boolean immediate = 
		castManager.softCast(campingFromUser, targetUser, result, chat);
		
//		if (immediate)
//			return result.provideCommandResult();
//		else
		return null;
	}
	
	public List<ResultFragment> cast(CampingUser caster, CampingUser victim, Message message) {
		CategoriedItems<String> pack = choosePack(message);
		
		String adj = categories.getRandom(ADJECTIVE_CATEGORY);
		String item = pack.getRandom(ITEM_CATEGORY);
		String excl = pack.getRandom(EXCLAMATION_CATEGORY);
		if (!StringUtil.endsWithPunctuation(excl)) {
			excl += "!";
		}
		
		List<ResultFragment> out = new ArrayList<ResultFragment>();
		out.add(new MentionFragment(caster));
		out.add(CASTS_THE);
		out.add(new TextFragment(adj, TextStyle.Bold));
		out.add(OF);
		out.add(new TextFragment(item, TextStyle.Bold));
		out.add(ON);
		out.add(new MentionFragment(victim));
		out.add(AND_YELLS);
		out.add(new TextFragment(excl, TextStyle.Bold));
		
		out.add(END_QUOTE);
		return out;
	}
	
	protected CategoriedItems<String> choosePack(Message message) {
		String msg = message.getText();
		
		CategoriedItems<String> chosenPack = null;
		int first = msg.indexOf(' ');
		int second = -1;
		if (first > 0) {
			second = msg.indexOf(' ', first + 1);
		}
		String word;
		if (second > 0) {
			word = msg.substring(second + 1);
			chosenPack = packs.get(word, false);
		}
		if (chosenPack == null && first > 0) {
			word = msg.substring(first + 1);
			chosenPack = packs.get(word, false);
		}
		
		if (chosenPack != null)
			return chosenPack;
		
		return packs.getRandomPack();
	}
	
	public SpellPacks getPacks() {
		return packs;
	}
	
	@Override
	public String getContainerName() {
		return SPELL;
	}
	
	@Override
	public SlashCommandType[] getSlashCommandsToRespondTo() {
		return SLASH_COMMANDS;
	}
	
	public void setAdjectives(List<String> adjectives) {
		categories.putAll(ADJECTIVE_CATEGORY, adjectives);
	}
	
	public void setValues(String genre, List<String> aliases, List<String> items, List<String> exclamations) {
		CategoriedItems<String> categories = packs.get(genre, true);
		
		if (aliases != null)
			packs.addAliases(genre, aliases);
		
		categories.putAll(ITEM_CATEGORY, items);
		
		categories.putAll(EXCLAMATION_CATEGORY, exclamations);
	}
	
	@Override
	public List<String> getCategoryNames() {
		List<String> extras = categories.getCategoryNames();
		int extraSize = extras.size();
		List<String> out = new ArrayList<>(packs.size() * 2 + extraSize);
		out.addAll(extras);
		packs.addCategoryNames(out);
		return out;
	}
	
	public void addPack(String name) {
		categories.put(PACK_CATEGORY, name);
		/* CategoriedItems<String> result = */
		packs.get(name, true);
	}
	
	public void addSpellItem(String genre, String value) {
		addSpellEntry(genre, ITEM_CATEGORY, value);
	}
	
	public void addSpellExclamation(String genre, String value) {
		addSpellEntry(genre, EXCLAMATION_CATEGORY, value);
	}
	
	protected void addSpellEntry(String genre, String category, String value) {
		CategoriedItems<String> cats = packs.get(genre, false);
		cats.put(category, value);
	}
	
	@Override
	public void addItem(String category, String value) {
		CategoriedItems<String> cats;
		if (category.contains(DELIMITER)) {
			int splitter = category.indexOf(AbstractCommand.DELIMITER);
			String genre = category.substring(0, splitter);
			category = category.substring(splitter + 1);
			
			cats = packs.get(genre, false);
		} else {
			cats = this.categories;
		}
		cats.put(category, value);
	}
	
	@Override
	public String getCommandName() {
		return SPELL;
	}
	
	@Override
	public int getSize(String s) {
		return categories.getSize(s);
	}
	
	@Override
	public String provideUiStatus() {
		TimesProvider<CampingUser> timeProvider = castManager.getTimeProvider();
		ByCalendar<CampingUser> nearestFuture = timeProvider.getNearestFuture();
		String s;
		if (nearestFuture != null) {
			s = nearestFuture.getFuture().toString();
		} else {
			s = "Unscheduled";
		}
		String timeString = "Next Run: " + s;
		
		String pendingString = castManager.getPendingString();
		
		return timeString + "\n" + pendingString;
	}
	
	@Override
	public void appendHelpText(SlashCommandType cmd, TextCommandResult result) {
		result.add("Available spell packs:");
		for (Entry<String, CategoriedItems<String>> e : packs.entrySet()) {
			result.newLine();
			String genre = e.getKey();
			
			result.add(genre);
		}
	}
	
	public SpeLLMCommand getSpeLLMCommand() {
		return speLLMCommand;
	}
}