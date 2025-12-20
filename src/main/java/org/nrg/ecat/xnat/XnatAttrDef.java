/*
 * ecat4xnat: org.nrg.ecat.xnat.XnatAttrDef
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat.xnat;

import java.lang.reflect.Array;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.nrg.attr.AbstractExtAttrDef;
import org.nrg.attr.AttributesOnlyAttrDef;
import org.nrg.attr.ConstantAttrDef;
import org.nrg.attr.EvaluableAttrDef;
import org.nrg.attr.ExtAttrDef;
import org.nrg.attr.ExtAttrException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.attr.NoUniqueValueException;
import org.nrg.attr.SingleValueTextAttr;
import org.nrg.ecat.Variable;


public abstract interface XnatAttrDef extends ExtAttrDef<Variable> {
    abstract class Abstract<V,A> extends AbstractExtAttrDef<Variable,V,A> implements XnatAttrDef {
        public Abstract(final String name, final Variable...attrs) {
            super(name,attrs);
        }
    }

    class ArrayElement extends Abstract<Object,String> {
        final Variable v;
        final int i;
        public ArrayElement(final String name, final Variable var, final int i) {
            super(name, var);
            this.v = var;
            this.i = i;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public Stream<ExtAttrValue> apply(final String a) throws ExtAttrException {
            return applyString(a);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String accumulate(final String a, final Map<? extends Variable, ? extends Object> m)
                throws ExtAttrException {
            final Object va = m.get(v);
            if (null == va) {
                throw new NoUniqueValueException(this.getName());
            }
            final Object o = Array.get(va, i);
            if (null == o) {
                throw new NoUniqueValueException(this.getName());
            }
            final String s = o.toString();
            if (null == a) {
                return s;
            } else if (!a.equals(s)) {
                throw new NoUniqueValueException(this.getName(), new String[]{a, s});
            } else {
                return a;
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String combine(final String a1, final String a2) throws ExtAttrException {
            if (null == a1 || (null != a2 && a1.equals(a2))) {
                return a2;
            } else if (null == a2) {
                return a1;
            } else {
                throw new NoUniqueValueException(this.getName(), new String[]{a1, a2});
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String identity() { return null; }
    }

    class AttributesOnly extends AttributesOnlyAttrDef<Variable,Object> implements XnatAttrDef {
        public AttributesOnly(final String name, final Map<String,Variable> attrdefs) {
            super(name, attrdefs, false);
        }

        public AttributesOnly(final String name, final String[] attrs, final Variable[] nattrs) {
            super(name, attrs, nattrs, false);
        }
    }

    class Constant extends ConstantAttrDef<Variable> implements XnatAttrDef {
        public Constant(final String name, final String value) {
            super(name, value);
        }
    }

    class Date extends DateBasedAttrDef {
        private static final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");

        public Date(final String name, final Variable var) {
            super(name, var);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public Stream<ExtAttrValue> apply(final java.util.Date a) throws ExtAttrException {
            return applyString(format.format(a));
        }
    }

    abstract class DateBasedAttrDef extends Abstract<java.util.Date,java.util.Date> {
        private final Variable var;

        protected DateBasedAttrDef(final String name, final Variable var) {
            super(name, var);
            this.var = var;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public java.util.Date accumulate(final java.util.Date a, final Map<? extends Variable,? extends java.util.Date> m)
        throws ExtAttrException {
            final java.util.Date v = m.get(var);
            if (null == a) {
                return v;
            } else if (!a.equals(v)) {
                throw new NoUniqueValueException(getName(), new String[]{a.toString(), v.toString()});
            } else {
                return a;
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public java.util.Date combine(final java.util.Date a1, final java.util.Date a2) throws ExtAttrException {
            if (null == a1 || (null != a2 && a1.equals(a2))) {
                return a2;
            } else if (null == a2) {
                return a1;
            } else {
                throw new NoUniqueValueException(getName(), new String[]{a1.toString(), a2.toString()});
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public java.util.Date identity() { return null; }
    }

    class Empty extends ConstantAttrDef<Variable> implements XnatAttrDef {
        public Empty(final String name) { super(name, null); }
    }

    class Text extends SingleValueTextAttr<Variable> implements XnatAttrDef {
        public Text(final String name, final Variable var) { super(name, var); }

        public Text(final String name, final Variable var, final String format) {
            super(name, var, false, format);
        }
    }

    class Word implements XnatAttrDef {
        private final EvaluableAttrDef<Variable,?,String> delegate;
        public Word(final String name, final Variable var) {
            delegate = new SingleValueTextAttr<Variable>(name, var);
        }

        public Word(final String name, final Variable var, final String format) {
            delegate = new SingleValueTextAttr<Variable>(name, var, false, format);
        }

        public Stream<ExtAttrValue> apply(final String a) throws ExtAttrException {
            return delegate.apply(a.replaceAll("\\W", "_"));
        }

        public Set<Variable> getAttrs() { return delegate.getAttrs(); }

        public String getName() { return delegate.getName(); }

        public boolean requires(final Variable attr) { return delegate.requires(attr); }
    }
}
