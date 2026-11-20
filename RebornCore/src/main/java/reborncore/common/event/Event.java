package reborncore.common.event;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.function.Function;

/**
 * A simple callback list, standing in for Fabric's {@code Event} for Reborn Core's and Tech Reborn's own events.
 *
 * @param <T> The listener type, which is also the type of the invoker that calls every listener.
 */
public final class Event<T> {
	private final Function<T[], T> invokerFactory;
	private T[] listeners;
	private volatile T invoker;

	@SuppressWarnings("unchecked")
	Event(Class<? super T> type, Function<T[], T> invokerFactory) {
		this.invokerFactory = invokerFactory;
		this.listeners = (T[]) Array.newInstance(type, 0);
		this.invoker = invokerFactory.apply(listeners);
	}

	/**
	 * @return An instance of the listener type that calls every registered listener.
	 */
	public T invoker() {
		return invoker;
	}

	public synchronized void register(T listener) {
		listeners = Arrays.copyOf(listeners, listeners.length + 1);
		listeners[listeners.length - 1] = listener;
		invoker = invokerFactory.apply(listeners);
	}
}
