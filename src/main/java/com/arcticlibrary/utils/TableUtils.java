//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.utils;

import com.arcticlibrary.ArcticLibrary;

import java.util.*;

public class TableUtils {
	@SafeVarargs
    public static <T> List<T> combine(List<T> tbl, T... other) {
		List<T> tblArray = new ArrayList<>(tbl);
		tblArray.addAll(List.of(other));
		return tblArray;
	}

	public static <T> T getRandomElement(List<T> tbls) {
		if (tbls.isEmpty()) return null;
		try{
			int index = range(0, tbls.size() - 1);
			return tbls.get(index);
		}catch (Exception e){ ArcticLibrary.LOGGER.error("An error occurred",e); }
		return null;
	}
	public static int range(int min, int max)
	{
		return (int) (min + (new Random().nextFloat() * (max - min)));
	}

	public static <T> Collection<T> iterToList(Iterable<T> iter) {
		List<T> tbl = new ArrayList<>();
		for (T t : iter) tbl.add(t);
		return tbl;
	}

	public static <T> T getRandomElement(T[] directions) {
		return getRandomElement( List.of(directions) );
	}

    public static <T> List<T> getDuplicates(Collection<T> tbl) {
    	List<T> visited = new ArrayList<>(), duplicates = new ArrayList<>();
		for (T t : tbl) {
			if (visited.contains(t)) duplicates.add(t);
			else visited.add(t);
		}
		return duplicates;
	}

    public static <T extends WeightedItem> T getWeightedRandom(T[] tbl) {
		double totalWeight = 0.0;
		for (T t : tbl) totalWeight += t.getWeight();
		int idx = 0;
		Random randomObject = new Random();
		double random = randomObject.nextFloat() * totalWeight;
		for (int i = 0; i < tbl.length; ++i)
		{
			random -= tbl[i].getWeight();
			if (random <= 0.0d)
			{
				idx = i;
				break;
			}
		}
		return tbl[idx];
    }
}