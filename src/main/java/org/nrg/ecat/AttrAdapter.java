/**
 * $Id: AttrAdapter.java,v 1.1 2006/12/21 19:13:16 karchie Exp $
 * Copyright (c) 2006 Washington University
 */
package org.nrg.ecat;

import java.util.Collection;
import java.util.List;
import java.util.LinkedList;
import java.util.Map;
import java.util.TreeMap;
import java.util.Set;
import java.util.HashSet;

import org.nrg.attr.AbstractAttrAdapter;
import org.nrg.attr.ReadableAttrDefSet;

/**
 * Concrete AttrAdapter for converting ECAT to external attributes
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public final class AttrAdapter extends AbstractAttrAdapter<ECATVar,Object> {
  private final Set<Map<ECATVar,Object>> ds;
  
  public AttrAdapter(final Collection<Map<ECATVar,Object>>[] ds, final ReadableAttrDefSet<ECATVar,Object>...attrs) {
    super(new AttrDefSet(), attrs);
    this.ds = new HashSet<Map<ECATVar,Object>>();
    for (final Collection<Map<ECATVar,Object>> c : ds)
      this.ds.addAll(c);
  }
  
  @Override
  public Collection<Map<ECATVar,Object>> getUniqueCombinationsGivenValues(Map<ECATVar,Object> given, Collection<ECATVar> attrs) {
    List<Map<ECATVar,Object>> combs = new LinkedList<Map<ECATVar,Object>>();
    
    if (attrs.size() == 0)      // special case for empty external attributes
      return combs;
    
    // Each map in the dataset is the set of variable values for a single scan.
    // For each set that matches the constraints, make a copy including only the requested attribute.
    combination_loop: for (final Map<ECATVar,Object> comb : ds) {
      // If any of the constraints don't match, move on to the next combination
      for (final Map.Entry<ECATVar,Object> e : given.entrySet()) {
        final ECATVar v = e.getKey();
        if (!comb.containsKey(v) || !comb.get(v).equals(e.getValue()))
          continue combination_loop;
      }

      // Passed all tests, make a copy of the values including only the requested attributes
      // and add it to the return set.
      final Map<ECATVar,Object> pruned = new TreeMap<ECATVar,Object>(comb);
      pruned.keySet().retainAll(attrs);
      combs.add(pruned);
    }
    
    return combs;
  }
}
