/**
 * $Id: XnatAttrDef.java,v 1.2.6.1 2007/11/06 18:31:39 karchie Exp $
 * Copyright (c) 2006,2007 Washington University
 */
package org.nrg.ecat.xnat;

import java.lang.reflect.Array;
import java.text.SimpleDateFormat;
import java.util.Map;

import org.nrg.attr.ExtAttrDef;
import org.nrg.attr.ConversionFailureException;
import org.nrg.ecat.Variable;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public abstract interface XnatAttrDef extends ExtAttrDef<Variable,Object> {
  public static abstract class Abstract extends ExtAttrDef.Abstract<Variable,Object> implements XnatAttrDef {
    public Abstract(final String name, final Variable...attrs) {
      super(name,attrs);
    }
  }
  
  public static class Constant extends ExtAttrDef.Constant<Variable,Object> implements XnatAttrDef {
    public Constant(final String name, final String value) {
      super(name, value);
    }
  }
  
  public static class Empty extends ExtAttrDef.Empty<Variable,Object> implements XnatAttrDef {
    public Empty(final String name) { super(name); }
  }
  
  public static class Text extends ExtAttrDef.Text<Variable,Object> implements XnatAttrDef {
    public Text(final String name, final Variable var, final String format) {
      super(name, var, format);
    }
    
    public Text(final String name, final Variable var) { super(name, var); }
  }
   
  public static class Word extends ExtAttrDef.Text<Variable,Object> implements XnatAttrDef {
      public Word(final String name, final Variable var, final String format) {
	  super(name, var, format);
      }
      
      public Word(final String name, final Variable var) { super(name, var); }
      
      @Override
      public String convertText(final Map<Variable,Object> vals) throws ConversionFailureException {
	  final String s = super.convertText(vals);
	  return null == s ? null : s.replaceAll("\\W", "_");
      }
  }
  
  public static class ArrayElement extends Abstract {
    final int i;
    public ArrayElement(final String name, final Variable var, final int i) {
      super(name, var);
      this.i = i;
    }
    
    @Override
    public String convertText(final Map<Variable,Object> vals) throws ConversionFailureException {
      assert getAttrs().size() == 1 : "Array element attribute must derive from exactly one variable";
      final Variable v = getAttrs().get(0);
      if (!vals.containsKey(v))
        throw new ConversionFailureException(getName(), null, "null");

      return Array.get(vals.get(v), i).toString();
    }
  }
  
  public static class Date extends Abstract {
    private static final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
    
    @Override
    public String convertText(final Map<Variable,Object> vals) throws ConversionFailureException {
      assert getAttrs().size() == 1 : "Date attributes must derive from exactly one variable";
      final Variable v = getAttrs().get(0);
      if (!vals.containsKey(v))
        throw new ConversionFailureException(getName(), null, "null");

      return format.format(vals.get(v));
    }
    
    public Date(final String name, final Variable var) { super(name, var); }
  }
  
  public static class Time extends Abstract {
    private static final SimpleDateFormat format = new SimpleDateFormat("HH:mm:ss");
    
    @Override
    public String convertText(final Map<Variable,Object> vals) throws ConversionFailureException {
      assert getAttrs().size() == 1 : "Time attributes must derive from exactly one variable";
      final Variable v = getAttrs().get(0);
      if (!vals.containsKey(v))
        throw new ConversionFailureException(getName(), null, "null");
      
      return format.format(vals.get(v));
    }
    
    public Time(final String name, final Variable var) { super(name, var); }
  }
  
  public static class AttributesOnly extends ExtAttrDef.AttributesOnly<Variable,Object> implements XnatAttrDef {
    public AttributesOnly(final String name, final Map<String,Variable> attrdefs) {
      super(name, attrdefs);
    }
    
    public AttributesOnly(final String name, final String[] attrs, final Variable[] nattrs) {
      super(name, attrs, nattrs);
    }
  }
}
