package reborncore.common.event;

import java.util.function.Function;

/**
 * Creates {@link Event}s, like Fabric's {@code EventFactory}.
 */
public final class EventFactory {
	private EventFactory() {
	}

	/**
	 * @param type           The listener type.
	 * @param invokerFactory Makes the invoker that calls every listener in the array.
	 */
	public static <T> Event<T> createArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
		return new Event<>(type, invokerFactory);
	}
}
