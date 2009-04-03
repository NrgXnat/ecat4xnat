/**
 * $Id: ECATSet.java,v 1.2 2007/08/08 20:09:46 karchie Exp $
 * Copyright (c) 2006 Washington University
 */
package org.nrg.ecat;

import static org.nrg.ecat.ECATVar.FRAME_START_TIME;
import static org.nrg.ecat.ECATVar.ORIGINAL_FILE_NAME;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Map;
import java.util.SortedMap;

import org.apache.log4j.BasicConfigurator;
import org.apache.log4j.Logger;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class ECATSet {
  private static final String ECAT_MAGIC = "MATRIX7";
  private static final int ECAT_MAGIC_OFFSET = 0;
  private static final int ECAT_MAGIC_SIZE = 14;

  private final Logger logger = Logger.getLogger(ECATSet.class);

  private final File root;
  private final File[] files;
  private final String desc;

  private final List<SortedMap<ECATVar,?>>[] values;

  public ECATSet(final File f, final Collection<ECATVar> vars) {
    this(new File[]{f}, vars);
  }


  @SuppressWarnings("unchecked")
  public ECATSet(final File[] fs, final Collection<ECATVar> vars) {
    root = fs[0];
    desc = buildDesc(fs);
    files = findECATFiles(fs);

    values = new List[files.length];

    for (int i = 0; i < files.length; i++) {
      final ECATFile ef;
      try {
	ef = new ECATFile(files[i],vars);
      } catch (IOException e) {
	logger.warn("unable to read ECAT file " + files[i], e);
	continue;
      }
      values[i] = ef.getValues();
    }
  }

  @Override
  public String toString() { return desc; }

  public File getRoot() { return root; }

  public File[] getFiles() {
    final File[] fs = new File[files.length];
    System.arraycopy(files, 0, fs, 0, files.length);
    return fs;
  }

  private String buildDesc(final File...fs) {
    final StringBuilder sb = new StringBuilder("ECAT session");
    if (fs.length > 1) {
      sb.append(" [");
    }

    sb.append(fs[0].getPath());
    for (int i = 1; i < fs.length; i++) {
      sb.append(", ");
      sb.append(fs[i].getPath());
    }

    if (fs.length > 1) {
      sb.append(" ]");
    }

    return sb.toString();
  }

  private File[] findECATFiles(File...fs) {
    final Queue<File> dirs = new LinkedList<File>();
    final List<File> files = new LinkedList<File>();

    for (final File f : fs) {
      (f.isDirectory() ? dirs : files).add(f);
    }

    for (File dir = dirs.poll(); dir != null; dir = dirs.poll()) {
      for (final File f : dir.listFiles()) {
	(f.isDirectory() ? dirs : files).add(f);
      }
    }

    for (Iterator<File> fi = files.iterator(); fi.hasNext(); ) {
      if (!isECATFile(fi.next()))
	fi.remove();
    }
    return files.toArray(new File[0]);
  }


  private boolean isECATFile(final File f) {
    final byte[] bytes = new byte[ECAT_MAGIC_SIZE];
    FileInputStream fin;
    try {
      fin = new FileInputStream(f);
    } catch (FileNotFoundException e) {
      return false;
    }
    try {
      fin.read(bytes, ECAT_MAGIC_OFFSET, ECAT_MAGIC_SIZE);
    } catch (IOException e) {
      return false;
    } finally {
      try { fin.close(); } catch (IOException ignore) {}
    }
    final String magic = new String(bytes);     // TODO: specify coding
    return magic.startsWith(ECAT_MAGIC);
  }


  public List<SortedMap<ECATVar,?>>[] getScans() {
    return values;
  }

  public static void main(String[] args) {
    BasicConfigurator.configure();
 
    final List<ECATVar> vars = new LinkedList<ECATVar>();
    vars.add(ORIGINAL_FILE_NAME);
    vars.add(FRAME_START_TIME);

    for (final String arg : args) {
      final ECATSet es = new ECATSet(new File(arg), vars);

      System.out.println("Root " + arg + "; found ECAT files: " + Arrays.asList(es.getFiles()));

      System.out.println("Scans:");
      for (final Collection<SortedMap<ECATVar,?>> scan : es.getScans()) {
	for (final Map<ECATVar,?> comb : scan)
	  for (Map.Entry<ECATVar,?> e : comb.entrySet())
	    System.out.println(" " + e.getKey() + " = " + e.getValue());
      }
    }
  }
}
