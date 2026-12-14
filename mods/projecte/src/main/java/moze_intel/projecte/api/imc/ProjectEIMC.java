package moze_intel.projecte.api.imc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * ProjectE's inter-mod messages, replacing Forge's {@code InterModComms}. The methods ProjectE accepts and their argument types
 * are declared in {@link IMCMethods}.
 * <p>
 * Send messages from a {@code "projecte:imc"} entrypoint implementing {@link Sender}: ProjectE runs those entrypoints once
 * during its setup, after every mod has initialized, and processes the queue right after.
 */
public final class ProjectEIMC {

	/**
	 * The {@code fabric.mod.json} entrypoint whose {@link Sender} sends messages to ProjectE.
	 */
	public static final String ENTRYPOINT = "projecte:imc";

	private static final List<Message> QUEUE = new ArrayList<>();
	private static boolean processed;

	private ProjectEIMC() {
	}

	/**
	 * Queues a message for ProjectE.
	 *
	 * @param senderModId The id of the mod sending the message.
	 * @param method      One of the methods in {@link IMCMethods}.
	 * @param thing       Supplies the message's argument.
	 *
	 * @return {@code false} if ProjectE has already processed its messages, so this one is ignored.
	 */
	public static synchronized boolean sendTo(@NotNull String senderModId, @NotNull String method, @NotNull Supplier<?> thing) {
		if (processed) {
			return false;
		}
		QUEUE.add(new Message(senderModId, method, thing));
		return true;
	}

	/**
	 * Hands every queued message to ProjectE and stops accepting new ones.
	 */
	@ApiStatus.Internal
	public static synchronized MessageStream drain() {
		processed = true;
		List<Message> messages = List.copyOf(QUEUE);
		QUEUE.clear();
		return filter -> messages.stream().filter(message -> filter.test(message.method()));
	}

	/**
	 * One queued message.
	 */
	public record Message(String senderModId, String method, Supplier<?> messageSupplier) {
	}

	@ApiStatus.Internal
	@FunctionalInterface
	public interface MessageStream {

		Stream<Message> getIMCStream(Predicate<String> methodFilter);
	}

	/**
	 * Implemented by a {@code "projecte:imc"} entrypoint to send messages with {@link #sendTo}.
	 */
	@FunctionalInterface
	public interface Sender {

		void sendIMC();
	}
}
