/**
 * Copyright (c) 2006 Washington University
 */
package org.nrg.ecat;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.LinkedList;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.Set;

import org.nrg.attr.AbstractAttrAdapter;
import org.nrg.attr.ReadableAttrDefSet;

/**
 * Concrete AttrAdapter for converting ECAT to external attributes
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public final class AttrAdapter extends AbstractAttrAdapter<ECATVar,Object> {
  private final Set<SortedMap<ECATVar,?>> ds;
  
  private AttrAdapter(ReadableAttrDefSet<ECATVar,Object>...attrs) {
	  super(new AttrDefSet(), attrs);
	  this.ds = new LinkedHashSet<SortedMap<ECATVar,?>>();
  }
  
  /**
   * Constructs an AttrAdapter for attributes in a single ECAT subheader (frame)
   * @param header
   * @param attrs
   */
  public AttrAdapter(final ECATHeader header, final ReadableAttrDefSet<ECATVar,Object>...attrs) {
	  this(attrs);
	  this.ds.add(header.getValues());
  }
  
  public AttrAdapter(final ECATFile f, final ReadableAttrDefSet<ECATVar,Object>...attrs) {
	  this(attrs);
	  this.ds.addAll(f.getScanValues());
  }
  
  public AttrAdapter(final ECATSet es, final ReadableAttrDefSet<ECATVar,Object>...attrs) {
	  this(attrs);
	  for (final ECATFile f : es.getFiles()) {
		  this.ds.addAll(f.getScanValues());
	  }
  }
  
  @Override
  public Collection<Map<ECATVar,Object>> getUniqueCombinationsGivenValues(Map<ECATVar,Object> given, Collection<ECATVar> attrs) {
    List<Map<ECATVar,Object>> combs = new LinkedList<Map<ECATVar,Object>>();
    
    if (attrs.size() == 0)      // special case for empty external attributes
      return combs;
    
    // Each map in the dataset is the set of variable values for a single scan.
    // For each set that matches the constraints, make a copy including only the requested attribute.
    combination_loop: for (final SortedMap<ECATVar,?> comb : ds) {
      // If any of the constraints don't match, move on to the next combination
      for (final Map.Entry<ECATVar,Object> e : given.entrySet()) {
        final ECATVar v = e.getKey();
        if (!comb.containsKey(v) || !comb.get(v).equals(e.getValue()))
          continue combination_loop;
      }

      // Passed all tests, make a copy of the values including only the requested attributes
      // and add it to the return set.
      final SortedMap<ECATVar,Object> pruned = new TreeMap<ECATVar,Object>(comb);
      pruned.keySet().retainAll(attrs);
      combs.add(pruned);
    }
    
    return combs;
  }
}
