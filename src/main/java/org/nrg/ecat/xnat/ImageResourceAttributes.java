/**
 * $Id: ImageResourceAttributes.java,v 1.2 2007/05/04 21:14:37 karchie Exp $
 * Copyright (c) 2006 Washington University
 */
package org.nrg.ecat.xnat;

import static org.nrg.ecat.Variable.*;

import org.nrg.attr.ReadableAttrDefSet;
import org.nrg.ecat.AttrDefSet;
import org.nrg.ecat.Variable;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
final class ImageResourceAttributes {
  private ImageResourceAttributes() {}  // no instantiation
  
  static public ReadableAttrDefSet<Variable,Object> get() { return s; }
  
  static final private AttrDefSet s = new AttrDefSet();
  
  static {
    s.add("URI");         // determined explicitly in code
    s.add("format", MAGIC_NUMBER);
    s.add("content", "RAW");
    s.add(new XnatAttrDef.AttributesOnly("dimensions",
        new String[]{"x","y","z","volumes"},
        new Variable[]{X_DIMENSION,Y_DIMENSION,Z_DIMENSION,NUM_FRAMES}
    ));
    s.add(new XnatAttrDef.AttributesOnly("voxelRes",
        new String[]{"x","y","z","units"},
        new Variable[]{X_PIXEL_SIZE,Y_PIXEL_SIZE,Z_PIXEL_SIZE,PIXEL_SIZE_UNITS}
    ));
  }
}
