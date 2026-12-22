package ca.hapke.campingbot.commands.spell;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import ca.hapke.campingbot.BotChoicePriority;
import ca.hapke.campingbot.CampingBot;
import ca.hapke.campingbot.CampingSystem;
import ca.hapke.campingbot.commands.api.BotCommandIds;
import ca.hapke.campingbot.commands.api.SlashCommand;
import ca.hapke.campingbot.commands.api.SlashCommandType;
import ca.hapke.campingbot.response.CommandResult;
import ca.hapke.campingbot.response.TextCommandResult;
import ca.hapke.campingbot.ui.spellm.SpellAffliction;
import ca.hapke.campingbot.ui.spellm.SpellTracker;
import ca.hapke.campingbot.users.CampingUser;
import ca.hapke.campingbot.util.glazedlists.MappedTransformationManager;
import ca.odell.glazedlists.BasicEventList;
import ca.odell.glazedlists.EventList;
import ca.odell.glazedlists.FunctionList;
import ca.odell.glazedlists.GlazedLists;
import ca.odell.glazedlists.ObservableElementList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * @author Nathan Hapke
 */
public class SpeLLMCommand extends SlashCommand {
	
	private static final String HP_COMMAND_NAME = "hp";
	public static final SlashCommandType SlashHpCommand = new SlashCommandType(HP_COMMAND_NAME, HP_COMMAND_NAME,
			BotCommandIds.SPELL | BotCommandIds.USE);
	
	private static final SlashCommandType[] SLASH_COMMANDS = new SlashCommandType[] { SlashHpCommand };
	private static final long spellmTrackerChannel = -5490707060l;
	private static final int QTY_TO_KEEP = 5;
	
	private final EventList<CampingUser> usersTracked = new BasicEventList<>();
	private final MappedTransformationManager<CampingUser, SpellTracker> toTracker;
	private final EventList<SpellTracker> trackers;
	
	private final CampingBot bot;
	private final EventList<SpellAffliction> availableAfflictions = new BasicEventList<>(QTY_TO_KEEP);
	private volatile GenerateAfflictionThread gat;
	
	public SpeLLMCommand(CampingBot bot) {
		this.bot = bot;
		toTracker = new MappedTransformationManager<>(user -> new SpellTracker(user));
		FunctionList<CampingUser, SpellTracker> trackersFcn = new FunctionList<>(usersTracked, toTracker);
		trackers = new ObservableElementList<>(trackersFcn, GlazedLists.beanConnector(SpellTracker.class));
		
		generateAfflictions();
	}
	
	private void generateAfflictions() {
		if (isGenerating()) {
			return;
		}
		CampingSystem system = CampingSystem.getInstance();
		if (system.isLlmEnabled()) {
			availableAfflictions.add(new SpellAffliction("nose", "itchy", "Fast generated for debugging purposes."));
			gat = new GenerateAfflictionThread(system.getLlmHost(), system.getLlmPort(), system.getLlmModel());
			gat.start();
		}
	}
	
	private class TokenAcceptor implements Consumer<String> {
		private StringBuilder sb = new StringBuilder();
		private int tokenCount = 0;
		
		@Override
		public synchronized void accept(String s) {
			sb.append(s);
			tokenCount++;
		}
		
		public synchronized String toString() {
			return sb.toString();
		}
		
		public synchronized int getTokenCount() {
			return tokenCount;
		}
	}
	
	public boolean isGenerating() {
		if (gat == null)
			return false;
		else
			return gat.running;
	}
	
	public String getThinking() {
		if (gat != null && gat.running) {
			TokenAcceptor thinking = gat.think;
			if (thinking != null) {
				return thinking.toString();
			}
		}
		return "";
	}
	
	public int getThinkingTokenCount() {
		if (gat != null && gat.running) {
			TokenAcceptor thinking = gat.think;
			if (thinking != null) {
				return thinking.getTokenCount();
			}
		}
		return 0;
	}
	
	private class GenerateAfflictionThread extends Thread {
		private String host;
		private int port;
		private String model;
		private volatile boolean running;
		private static final String PROMPT = "An extremely sarcastic wizard is casting a spell on a victim. Choose a relatively insignificant body part, and give it a significantly annoying ailment. The body part can be internal, or external. Choose a silly body part. The ailment should be funny. Limit yourself to generating a maximum of 10 options. Output the result in brackets of the form: [body part] [ailment]. I only want the funniest body part and ailment. Do not output any text outside of the brackets.";
		private volatile TokenAcceptor think, finalResponse;
		
		public GenerateAfflictionThread(String host, int port, String model) {
			this.host = host;
			this.port = port;
			this.model = model;
		}
		
		@Override
		public void run() {
			this.running = true;
			while (availableAfflictions.size() < QTY_TO_KEEP) {
				think = new TokenAcceptor();
				finalResponse = new TokenAcceptor();
				long startTime = System.currentTimeMillis();
				
				ObjectMapper M = new ObjectMapper();
				try {
					//@formatter:off
					String body = M.writeValueAsString(
							Map.of(
									"model", 		model, 
									"prompt", 	PROMPT, 
									"stream", 	true, 
									"options", 	Map.of("num_ctx", 8192, "num_predict", -1, "temperature", 0.7)));
					
					HttpRequest req = HttpRequest.newBuilder()
							.uri(URI.create("http://" + host + ":" + port	+ "/api/generate"))
							.header("Content-Type", "application/json")
							.timeout(java.time.Duration.ofMinutes(15))
							.POST(HttpRequest.BodyPublishers.ofString(body))
							.build();
					//@formatter:on
					HttpClient http = HttpClient.newHttpClient();
					HttpResponse<Stream<String>> res = http.send(req, HttpResponse.BodyHandlers.ofLines());
					
					try (Stream<String> lines = res.body()) {
						if (res.statusCode() < 200 || res.statusCode() >= 300) {
							throw new IOException(
									"Ollama returned HTTP " + res.statusCode() + ": " + lines.collect(java.util.stream.Collectors.joining("\n")));
						}
						Iterator<String> iterator = lines.iterator();
						while (iterator.hasNext()) {
							String line = iterator.next();
							if (line.isBlank())
								continue;
							JsonNode n = M.readTree(line);
							JsonNode errorNode = n.get("error");
							if (errorNode != null && !errorNode.isNull())
								throw new IOException("Ollama: " + errorNode.asString());
							JsonNode thinkingNode = n.get("thinking");
							if (thinkingNode != null && !thinkingNode.isNull())
								think.accept(thinkingNode.asString());
							
							JsonNode responseNode = n.get("response");
							if (responseNode != null && !responseNode.isNull())
								finalResponse.accept(responseNode.asString());
						}
					}
					String fr = finalResponse.toString();
					if (!fr.isEmpty()) {
						try {
							int firstOpenBracket = fr.indexOf('[');
							int firstCloseBracket = fr.indexOf(']');
							String bodyPart = fr.substring(firstOpenBracket + 1, firstCloseBracket).replaceAll("\\*", "");
							
							int secondOpenBracket = fr.indexOf('[', firstCloseBracket + 1);
							int secondCloseBracket = fr.indexOf(']', firstCloseBracket + 1);
							
							String aff = fr.substring(secondOpenBracket + 1, secondCloseBracket).replaceAll("\\*", "");
							
							SpellAffliction affliction = new SpellAffliction(bodyPart, aff, think.toString());
							availableAfflictions.getReadWriteLock().writeLock().lock();
							availableAfflictions.add(affliction);
							availableAfflictions.getReadWriteLock().writeLock().unlock();
							System.out.println("Generated affliction in " + (System.currentTimeMillis() - startTime) + "ms.");
						} catch (Exception e) {
							System.err.println("Failed to create affliction");
						}
					}
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
			running = false;
		}
	}
	
	public void cast(CampingUser caster, CampingUser target, String spellMessage) {
		SpellTracker casterTracker = getTracker(caster);
		SpellTracker targetTracker = getTracker(target);
		int castPower = casterTracker.getCastPower();
		
		SpellAffliction affliction = null;
		if (!availableAfflictions.isEmpty()) {
			try {
				availableAfflictions.getReadWriteLock().writeLock().lock();
				affliction = availableAfflictions.getFirst();
				availableAfflictions.remove(0);
			} finally {
				availableAfflictions.getReadWriteLock().writeLock().unlock();
			}
		}
		
		targetTracker.takeDamage(castPower, affliction);
		generateAfflictions();
		
		try {
			sendStatusToLogChannel(spellMessage, caster, target);
		} catch (TelegramApiException e) {
			e.printStackTrace();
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
	
	@Override
	public SlashCommandType[] getSlashCommandsToRespondTo() {
		return SLASH_COMMANDS;
	}
	
	@Override
	public CommandResult respondToSlashCommand(SlashCommandType command, Message message, Long chatId, CampingUser campingFromUser)
			throws TelegramApiException {
		CampingUser targetUser = bot.findTarget(message, false, true, BotChoicePriority.Last);
		if (targetUser != null) {
			return sendStatusToLogChannel(null, targetUser, targetUser);
		}
		return null;
	}
	
	private CommandResult sendStatusToLogChannel(String spellMessage, CampingUser caster, CampingUser victim) throws TelegramApiException {
		TextCommandResult result = new TextCommandResult(SlashHpCommand);
		
		if (spellMessage != null) {
			result.add(spellMessage);
			result.newLine();
			result.newLine();
		}
		
		if (victim != null) {
			SpellTracker victimTracker = getTracker(victim);
			result.add(victim);
			result.add(" has ");
			result.add(victimTracker.getHp());
			result.add("/");
			result.add(SpellTracker.FULL_HP);
			result.add(" Health Points (HP).");
			result.newLine();
			List<SpellAffliction> afflictions = victimTracker.getAfflictions();
			if (!afflictions.isEmpty()) {
				result.newLine();
				result.add(victim);
				result.add("'s ");
				
				int qty = afflictions.size();
				for (int i = 0; i < qty; i++) {
					SpellAffliction affliction = afflictions.get(i);
					if (i > 0) {
						if (i == qty - 1) {
							result.add(" and ");
						} else {
							result.add(", ");
						}
					}
					result.add(affliction.bodyPart());
					result.add(" is afflicted with '");
					result.add(affliction.affliction());
					result.add("'");
				}
			}
		}
		if (caster != null) {
			result.newLine();
			SpellTracker casterTracker = getTracker(caster);
			result.add(caster);
			result.add(" has ");
			
			result.add(addDecimalPlace(casterTracker.getBp()));
			result.add("/");
			result.add(addDecimalPlace(SpellTracker.FULL_BP));
			result.add(" Balls Points (BP).");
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
	
	public EventList<SpellTracker> getTrackers() {
		return trackers;
	}
	
	public EventList<SpellAffliction> getAfflictions() {
		return availableAfflictions;
	}
}
