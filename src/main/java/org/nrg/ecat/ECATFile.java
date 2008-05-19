/**
 * $Id: ECATFile.java,v 1.2 2007/02/07 04:06:47 karchie Exp $
 * Copyright (c) 2006,2007 Washington University
 */
package org.nrg.ecat;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

import java.lang.reflect.Array;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedList;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeMap;
import java.util.Queue;
import java.util.HashSet;
import java.util.TreeSet;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public class ECATFile {
  private static final long RECORD_SIZE = 512L;
  private static final int MAIN_HDR_RECORD = 1;
  private static final int FIRST_DIR_RECORD = 2;
  private static final int FILE_TYPE_OFFSET = 50;     // main header variable FILE_TYPE

  private final Map<ECATVar,Object> mainHeader;
  private final List<Map<ECATVar,Object>> frames;
  
  public ECATFile(final File f, final Collection<ECATVar> vars) throws IOException {
    mainHeader = new HashMap<ECATVar,Object>();
    frames = new LinkedList<Map<ECATVar,Object>>();
    
    final FileInputStream fin = new FileInputStream(f);
    final FileChannel fc = fin.getChannel();
    
    // Read the main header.
    final MappedByteBuffer bbuf = fc.map(FileChannel.MapMode.READ_ONLY,
        (MAIN_HDR_RECORD-1)*RECORD_SIZE, RECORD_SIZE);
    
    final Collection<ECATVar> sortedVars = new TreeSet<ECATVar>(vars);
    for (final ECATVar v : new TreeSet<ECATVar>(sortedVars))
      if (v.header.equals(ECATVar.Header.MAIN)) {
        mainHeader.put(v, v.getValue(bbuf));
      }

    final int fileType = bbuf.getShort(FILE_TYPE_OFFSET);
    
    // Walk the directory(ies) to build a list of subheaders
    final Queue<Integer> directories = new LinkedList<Integer>();
    directories.add(FIRST_DIR_RECORD);
    final List<Integer> subheaders = new LinkedList<Integer>();
    for (Integer dirrec = directories.poll(); dirrec != null; dirrec = directories.poll()) {
      final MappedByteBuffer dbbuf = fc.map(FileChannel.MapMode.READ_ONLY,
          (dirrec-1)*RECORD_SIZE, RECORD_SIZE);
      
      // First examine the directory info to see if this record points
      // to another directory.
      dbbuf.getInt();  // # of entries free
      final int nextDirRecord = dbbuf.getInt();
      dbbuf.getInt(); // previous directory record
      final int nEntriesUsed = dbbuf.getInt();
            
      if (nextDirRecord != FIRST_DIR_RECORD)
        directories.add(nextDirRecord);
      
      // Now add all referred subheaders to the list.
      for (int i = 0; i < nEntriesUsed; i++) {
        dbbuf.getInt();          // ID
        final int subhRec = dbbuf.getInt();
        dbbuf.getInt(); // last data record
        final int status = dbbuf.getInt();
        if (status == 1)
          subheaders.add(subhRec);
      }
    }
    
    // Now read each subheader to extract variables.
    for (final int subhrec : subheaders) {
      final MappedByteBuffer shbbuf = fc.map(FileChannel.MapMode.READ_ONLY,
          (subhrec-1)*RECORD_SIZE, RECORD_SIZE);
      
      final Map<ECATVar,Object> vals = new TreeMap<ECATVar,Object>();
        for (final ECATVar v : sortedVars)
          if (ECATVar.getHeaderType(fileType).equals(v.header))
            vals.put(v, v.getValue(shbbuf));
        
      frames.add(vals);
    }
    
    fc.close();
    fin.close();
  }
    
  private Collection<Map<ECATVar,Object>>
  getValues(final Collection<Map<ECATVar,Object>> c, final Map<ECATVar,Object> init) {
    for (final Map<ECATVar,Object> frame : frames) {
      final Map<ECATVar,Object> vals = new TreeMap<ECATVar,Object>(init);
      vals.putAll(frame);
      c.add(vals);
    }
    return c;
  }
  
  /**
   * @return Set of all distinct variable value combinations in the file
   */
  public Collection<Map<ECATVar,Object>> getValues() {
    return getValues(new HashSet<Map<ECATVar,Object>>(),mainHeader);
  }
  
  /**
   * @return List of all headers in the file
   */
  public Collection<Map<ECATVar,Object>> getHeaders() {
    return getValues(new LinkedList<Map<ECATVar,Object>>(),new HashMap<ECATVar,Object>());
  }
  
  /**
   * @return List of all frames in the file
   */
  public Collection<Map<ECATVar,Object>> getFrames() {
    return getValues(new LinkedList<Map<ECATVar,Object>>(),mainHeader);
  }
  
  private static final String attrFormat = "<var name=\"%1$s\" offset=\"%2$d\" type=\"%3$s\"%4$s>%5$s</var>";
  private static final String arrayFormat = "<v>%2$s</v>";
  private static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
  private static final Map<String,String> types = new HashMap<String,String>();
  static {
    types.put("java.lang.String","xs:string");
    types.put("java.lang.Integer","xs:integer");
    types.put("int","xs:integer");
    types.put("java.lang.Short","xs:short");
    types.put("short","xs:short");
    types.put("java.lang.Float", "xs:float");
    types.put("float","xs:float");
  }
  
  private static void printXML(final Map<ECATVar,Object> vals) {
    for (final Map.Entry<ECATVar,Object> e : vals.entrySet()) {
      final ECATVar v = e.getKey();
      final Object val = e.getValue();
      final Class<?> c = val.getClass();
      if (c.isArray()) {
        final StringBuilder sb = new StringBuilder();
        final int length = Array.getLength(val);
        for (int i = 0; i < length; i++)
          sb.append(String.format(arrayFormat, i,Array.get(val, i)));
        System.out.println(String.format(attrFormat, v.name, v.offset,
            types.get(c.getComponentType().getName()),
            " count=\"" + length + "\"", sb.toString()));
      } else {
        System.out.println(String.format(attrFormat, v.name, v.offset,
            types.get(c.getName()), "", val));
      }
    }
  }
  
  public static void main(final String[] args) throws IOException {
    System.out.println(XML_HEADER);
    for (final String arg : args) {
      final ECATFile ef = new ECATFile(new File(arg), ECATVar.getVars());
      
      System.out.println(String.format("<ecatfile xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" name=\"%1$s\">", arg));
      
      Iterator<Map<ECATVar,Object>> vi = ef.getHeaders().iterator();
      final Map<ECATVar,Object> main = vi.next();
      
      printXML(main);
      
      while (vi.hasNext()) {
        final Map<ECATVar,Object> sub = vi.next();
        final ECATVar v = new LinkedList<ECATVar>(sub.keySet()).get(0);
        if (v == null) continue;
        System.out.println(String.format("<subheader type=\"%1$s\">", ECATVar.getHeaderName(v.header)));
        printXML(sub);
        System.out.println("</subheader>");
      }
            
      System.out.println("</ecatfile>");
    }
  }
}
