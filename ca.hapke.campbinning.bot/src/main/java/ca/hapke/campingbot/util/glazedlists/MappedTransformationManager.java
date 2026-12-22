package ca.hapke.campingbot.util.glazedlists;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import ca.odell.glazedlists.FunctionList;

/**
 * @author Nathan Hapke
 */
public class MappedTransformationManager<K, V>
		implements Function<K, V>, /* FunctionListMultiCore.Function<K, V>, */ FunctionList.Function<K, V> {
	private Function<K, V> forward;

	private Map<K, V> map = new ConcurrentHashMap<>();
	private Map<V, K> reverseMap = new ConcurrentHashMap<>();

	private ca.odell.glazedlists.FunctionList.Function<V, K> reverseFcn = new ca.odell.glazedlists.FunctionList.Function<V, K>() {
		@Override
		public K evaluate(V v) {
			return reverseMap.get(v);
		}
	};

	public MappedTransformationManager(Function<K, V> forward) {
		this.forward = forward;
	}

	/**
	 * Can't make 3 constructors, because java can't tell the difference in the
	 * signatures when using an lambda
	 */
	public static <K, V> Function<K, V> convert(ca.odell.glazedlists.FunctionList.Function<K, V> flFwd) {
		return new Function<>() {
			@Override
			public V apply(K t) {
				return flFwd.evaluate(t);
			}
		};
	}

//	public static <K, V> Function<K, V> convert(
//			ca.hapke.glazedlists.multicore.FunctionListMultiCore.Function<K, V> flmcFwd) {
//		return new Function<>() {
//			@Override
//			public V apply(K t) {
//				return flmcFwd.evaluate(t);
//			}
//		};
//	}

	public V apply(K k) {
		V item = map.get(k);
		if (item == null) {
			item = forward.apply(k);
			map.put(k, item);
			reverseMap.put(item, k);
		}
		return item;
	}

	@Override
	public V evaluate(K sourceValue) {
		return apply(sourceValue);
	}

	public boolean containsKey(K key) {
		return map.containsKey(key);
	}

	public void remove(K item) {
		map.remove(item);
	}

	public Collection<V> values() {
		return map.values();
	}

	public ca.odell.glazedlists.FunctionList.Function<V, K> getReverseFunction() {
		return reverseFcn;
	}
}
