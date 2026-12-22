package ca.hapke.campingbot.commands.spell;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;

import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import ca.hapke.campingbot.BotChoicePriority;
import ca.hapke.campingbot.CampingBot;
import ca.hapke.campingbot.commands.api.BotCommandIds;
import ca.hapke.campingbot.commands.api.SlashCommand;
import ca.hapke.campingbot.commands.api.SlashCommandType;
import ca.hapke.campingbot.response.CommandResult;
import ca.hapke.campingbot.response.TextCommandResult;
import ca.hapke.campingbot.response.fragments.TextFragment;
import ca.hapke.campingbot.response.fragments.TextStyle;
import ca.hapke.campingbot.ui.spellm.SpellAffliction;
import ca.hapke.campingbot.ui.spellm.SpellTracker;
import ca.hapke.campingbot.users.CampingUser;
import ca.hapke.campingbot.util.glazedlists.MappedTransformationManager;
import ca.odell.glazedlists.BasicEventList;
import ca.odell.glazedlists.EventList;
import ca.odell.glazedlists.FunctionList;
import ca.odell.glazedlists.GlazedLists;
import ca.odell.glazedlists.ObservableElementList;

/**
 * @author Nathan Hapke
 */
public class SpeLLMCommand extends SlashCommand {
	
	private static final String HP_COMMAND_NAME = "hp";
	public static final SlashCommandType SlashHpCommand = new SlashCommandType(HP_COMMAND_NAME, HP_COMMAND_NAME,
			BotCommandIds.SPELL | BotCommandIds.USE);
	
	private static final SlashCommandType[] SLASH_COMMANDS = new SlashCommandType[] { SlashHpCommand };
	private static final long spellmTrackerChannel = -5490707060l;
	
	private final EventList<CampingUser> usersTracked = new BasicEventList<>();
	private final MappedTransformationManager<CampingUser, SpellTracker> toTracker;
	private final EventList<SpellTracker> trackers;
	
	private final CampingBot bot;
	private ArrayBlockingQueue<SpellAffliction> availableAfflictions;
	
	public SpeLLMCommand(CampingBot bot) {
		this.bot = bot;
		toTracker = new MappedTransformationManager<>(user -> new SpellTracker(user));
		FunctionList<CampingUser, SpellTracker> trackersFcn = new FunctionList<>(usersTracked, toTracker);
		trackers = new ObservableElementList<>(trackersFcn, GlazedLists.beanConnector(SpellTracker.class));
		
		availableAfflictions = new ArrayBlockingQueue<>(20);
		
		for (int i = 0; i < 20; i++) {
			availableAfflictions.add(new SpellAffliction("body part " + ((char) ('A' + (i))), "affliction " + (i + 1)));
		}
	}
	
	public void cast(CampingUser caster, CampingUser target) {
		SpellTracker casterTracker = getTracker(caster);
		SpellTracker targetTracker = getTracker(target);
		int castPower = casterTracker.getCastPower();
		
		SpellAffliction affliction;
		try {
			affliction = availableAfflictions.take();
			targetTracker.takeDamage(castPower, affliction);
		} catch (InterruptedException e) {
		}
		
		try {
			sendStatusToLogChannel(caster, target);
		} catch (TelegramApiException e) {
		}
	}
	
	public SpellTracker getTracker(CampingUser target) {
		if (target == null) {
			throw new IllegalArgumentException("Target cannot be null");
		}
		SpellTracker result = toTracker.apply(target);
		if (!usersTracked.contains(target)) {
			usersTracked.add(target);
		}
		return result;
	}
	
	public EventList<SpellTracker> getTrackers() {
		return trackers;
	}
	
	@Override
	public SlashCommandType[] getSlashCommandsToRespondTo() {
		return SLASH_COMMANDS;
	}
	
	@Override
	public CommandResult respondToSlashCommand(SlashCommandType command, Message message, Long chatId, CampingUser campingFromUser)
			throws TelegramApiException {
		CampingUser targetUser = bot.findTarget(message, false, true, BotChoicePriority.Last);
		if (targetUser != null) {
			return sendStatusToLogChannel(targetUser);
		}
		return null;
	}
	
	private CommandResult sendStatusToLogChannel(CampingUser... users) throws TelegramApiException {
		boolean first = true;
		TextCommandResult result = new TextCommandResult(SlashHpCommand);
		for (CampingUser targetUser : users) {
			if (first) {
				first = false;
			} else {
				result.newLine();
				result.newLine();
			}
			
			SpellTracker tracker = getTracker(targetUser);
			result.add(targetUser);
			result.newLine();
			result.add("HP: ");
			result.add(tracker.getHp());
			result.add("/");
			result.add(SpellTracker.FULL_HP);
			result.newLine();
			result.add("BP: ");
			result.add(addDecimalPlace(tracker.getBp()));
			result.add("/");
			result.add(addDecimalPlace(SpellTracker.FULL_BP));
			
			List<SpellAffliction> afflictions = tracker.getAfflictions();
			if (!afflictions.isEmpty()) {
				result.newLine();
				result.add(new TextFragment("Afflictions (" + afflictions.size() + ")", TextStyle.Underline));
				
				for (SpellAffliction affliction : afflictions) {
					result.newLine();
					result.add(affliction.bodyPart());
					result.add(" - ");
					result.add(affliction.affliction());
				}
			}
		}
		
		result.send(bot, spellmTrackerChannel);
		return result;
	}
	
	private String addDecimalPlace(int amount) {
		if (amount < 10) {
			return "" + amount;
		} else {
			return (amount / 10) + "." + (amount % 10);
		}
	}
	
	@Override
	public void appendHelpText(SlashCommandType cmd, TextCommandResult result) {
		result.add("Shows the current HP and BP of a user.");
		result.newLine();
		result.add("Usage: /" + cmd.slashCommand + " @username");
	}
	
	@Override
	public String provideUiStatus() {
		StringBuilder sb = new StringBuilder();
		sb.append("Spell Tracker: ");
		sb.append(trackers.size());
		for (CampingUser user : usersTracked) {
			SpellTracker tracker = toTracker.apply(user);
			sb.append("\n");
			sb.append(user);
			sb.append(" - HP: ");
			sb.append(tracker.getHp());
			sb.append(", BP: ");
			sb.append(tracker.getBp());
		}
		return sb.toString();
	}
	
	@Override
	public String getCommandName() {
		return HP_COMMAND_NAME;
	}
}
