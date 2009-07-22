/**
 * Copyright (c) 2006,2009 Washington University
 */
package org.nrg.ecat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.Set;

import org.nrg.attr.AbstractAttrAdapter;
import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ReadableAttrDefSet;

/**
 * Concrete AttrAdapter for converting ECAT to external attributes
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public final class AttrAdapter extends AbstractAttrAdapter<Variable,Object> {
  private final Set<SortedMap<Variable,?>> ds;
  
  private AttrAdapter(ReadableAttrDefSet<Variable,Object>...attrs) {
	  super(new AttrDefSet(), attrs);
	  this.ds = new LinkedHashSet<SortedMap<Variable,?>>();
  }
  
  /**
   * Constructs an AttrAdapter for attributes in a single ECAT subheader (frame)
   * @param header
   * @param attrs
   */
  public AttrAdapter(final Header header, final ReadableAttrDefSet<Variable,Object>...attrs) {
	  this(attrs);
	  this.ds.add(header.getValues());
  }
  
  public AttrAdapter(final MatrixDataFile f, final ReadableAttrDefSet<Variable,Object>...attrs) {
	  this(attrs);
	  this.ds.addAll(f.getScanValues());
  }
  
  public AttrAdapter(final FileSet es, final ReadableAttrDefSet<Variable,Object>...attrs) {
	  this(attrs);
	  for (final MatrixDataFile f : es.getFiles()) {
		  this.ds.addAll(f.getScanValues());
	  }
  }
  
  @Override
  public Collection<Map<Variable,Object>> getUniqueCombinationsGivenValues(Map<Variable,Object> given,
		  Collection<Variable> attrs,
		  Map<Variable,ConversionFailureException> failures) {
    List<Map<Variable,Object>> combs = new ArrayList<Map<Variable,Object>>();
    
    if (attrs.size() == 0) {    // special case for empty external attributes
      return combs;
    }
    
    // Each map in the dataset is the set of variable values for a single scan.
    // For each set that matches the constraints, make a copy including only the requested attribute.
    combination_loop: for (final SortedMap<Variable,?> comb : ds) {
      // If any of the constraints don't match, move on to the next combination
      for (final Map.Entry<Variable,Object> e : given.entrySet()) {
        final Variable v = e.getKey();
        if (!comb.containsKey(v) || !comb.get(v).equals(e.getValue())) {
          continue combination_loop;
        }
      }

      // Passed all tests, make a copy of the values including only the requested attributes
      // and add it to the return set.
      final SortedMap<Variable,Object> pruned = new TreeMap<Variable,Object>(comb);
      pruned.keySet().retainAll(attrs);
      combs.add(pruned);
    }
    
    return combs;
  }
}
