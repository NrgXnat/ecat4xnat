/**
 * $Id: ECATVar.java,v 1.2 2007/02/16 17:34:54 karchie Exp $
 * Copyright (c) 2006 Washington University
 */
package org.nrg.ecat;

import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedList;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public abstract class ECATVar implements Comparable<ECATVar> {
  private static final String CHARSET = "US-ASCII";
  private static final Map<Header,Collection<ECATVar>> vars = new TreeMap<Header,Collection<ECATVar>>();
  
  public static Collection<ECATVar> getVars() {
    final Collection<ECATVar> l = new LinkedList<ECATVar>();
    for (final Collection<ECATVar> var : vars.values())
      l.addAll(var);
    return l;
  }
  
  private static final Map<Integer,Header> fileTypes = new HashMap<Integer,Header>();
  static {
    fileTypes.put(6,Header.IMAGE);    // Volume 8
    fileTypes.put(7,Header.IMAGE);    // Volume 16
  }
  
  public static Header getHeaderType(final int fileType) { return fileTypes.get(fileType); }

  private static final Map<Header,String> headerNames = new HashMap<Header,String>();
  static {
    headerNames.put(Header.MAIN, "Main");
    headerNames.put(Header.IMAGE, "Image");
  }

  public static String getHeaderName(final Header header) { return headerNames.get(header); }
  

  protected final String name;
  protected final int offset;
  protected final int size;
  protected final Header header;

  private ECATVar(final Header header, final String name, final int offset, final int size) {
    this.header = header; this.name = name; this.offset = offset; this.size = size;
    if (!vars.containsKey(header))
      vars.put(header, new TreeSet<ECATVar>());
    if (offset >= 0) {
      assert ! vars.get(header).contains(this);
      vars.get(header).add(this);
    }
  }
  
  @Override
  public String toString() {
    return name + " (offset " + offset + ")";
  }
  
  public int compareTo(ECATVar o) {
    final int hc = this.header.compareTo(o.header);
    return hc == 0 ? offset-o.offset : hc;
  }
  
  public static enum Header {
    MAIN, IMAGE
  };
  
  public abstract Object getValue(ByteBuffer bb);
  
  private final static class Constant extends ECATVar {
    private static int offset = -1;     // each constant gets its own (negative) offset
    private final Object o;
    public Constant(final Header header, final String name, final Object o) {
      super(header, name,offset--,-1); 
      this.o = o;
    }
    @Override
    public Object getValue(final ByteBuffer bb) {
      return o;
    }
  }
  
  
  private static class CharVar extends ECATVar {
    public CharVar(final Header header, final String name, final int offset, final int size) {
      super(header,name,offset,size);
    }
    @Override
    public String getValue(final ByteBuffer bb) {
      final byte[] bytes = new byte[size];
      bb.position(offset);
      bb.get(bytes, 0, size);
      int len;
      for (len = 0; len < size; len++)
        if (bytes[len] == 0) break;
      try {
        return new String(bytes, 0, len, CHARSET);
      } catch (UnsupportedEncodingException e) {
        throw new RuntimeException(e);  // US-ASCII is unsupported?!
      }
    }
  }

  private static class ShortVar extends ECATVar {
    public ShortVar(final Header header, final String name, final int offset) {
      super(header,name,offset,Short.SIZE/Byte.SIZE);
    }
    @Override
    public Short getValue(final ByteBuffer bb) {
      return bb.getShort(offset);
    }
  }
  
  private static class ShortArray extends ECATVar {
    final int n;
    public ShortArray(final Header header, final String name, final int offset, final int n) {
      super(header,name,offset,Short.SIZE/Byte.SIZE*n);
      this.n = n;
    }
    @Override
    public short[] getValue(final ByteBuffer bb) {
      bb.position(offset);
      final short[] s = new short[n];
      bb.asShortBuffer().get(s);
      return s;
    }
  }
  
  private static class IntVar extends ECATVar {
    public IntVar(final Header header, final String name, final int offset) {
      super(header,name,offset,Integer.SIZE/Byte.SIZE);
    }
    @Override
    public Integer getValue(final ByteBuffer bb) {
      return bb.getInt(offset);
    }
  }
  
  private static class RealVar extends ECATVar {
    public RealVar(final Header header, final String name, final int offset) {
      super(header, name,offset,Float.SIZE/Byte.SIZE);
    }
    @Override
    public Float getValue(final ByteBuffer bb) {
      return bb.getFloat(offset);
    }
  }
  
  private static class RealArray extends ECATVar {
    final int n;
    public RealArray(final Header header, final String name, final int offset, final int n) {
      super(header,name,offset,Float.SIZE/Byte.SIZE*n);
      this.n = n;
    }
    @Override
    public float[] getValue(final ByteBuffer bb) {
      bb.position(offset);
      final float[] f = new float[n];
      bb.asFloatBuffer().get(f);
      return f;
    }
  }
  
  private static class DateTimeVar extends ECATVar {
    public DateTimeVar(final Header header, final String name, final int offset) {
      super(header,name,offset,4);
    }
    @Override
    public Date getValue(final ByteBuffer bb) {
      final long t = bb.getInt(offset) * 1000L;
      return new Date(t);
    }
  }
  
  // main header
  public final static ECATVar MAGIC_NUMBER = new CharVar(Header.MAIN,"MAGIC_NUMBER",0,14);
  public final static ECATVar ORIGINAL_FILE_NAME = new CharVar(Header.MAIN,"ORIGINAL_FILE_NAME",14,32);
  public final static ECATVar SW_VERSION = new ShortVar(Header.MAIN,"SW_VERSION",46);
  public final static ECATVar SYSTEM_TYPE = new ShortVar(Header.MAIN,"SYSTEM_TYPE",48);
  public final static ECATVar FILE_TYPE = new ShortVar(Header.MAIN,"FILE_TYPE",50);
  public final static ECATVar SERIAL_NUMBER = new CharVar(Header.MAIN,"SERIAL_NUMBER",52,10);
  public final static ECATVar SCAN_START_TIME = new DateTimeVar(Header.MAIN,"SCAN_START_TIME",62); 
  public final static ECATVar ISOTOPE_NAME = new CharVar(Header.MAIN,"ISOTOPE_NAME",66,8);
  public final static ECATVar ISOTOPE_HALFLIFE = new RealVar(Header.MAIN,"ISOTOPE_HALFLIFE",74);
  public final static ECATVar RADIOPHARMACEUTICAL = new CharVar(Header.MAIN,"RADIOPHARMACEUTICAL",78,32);
  public final static ECATVar GANTRY_TILT = new RealVar(Header.MAIN,"GANTRY_TILT",110);
  public final static ECATVar GANTRY_ROTATION = new RealVar(Header.MAIN,"GANTRY_ROTATION",114);
  public final static ECATVar BED_ELEVATION = new RealVar(Header.MAIN,"BED_ELEVATION",118);
  public final static ECATVar INTRINSIC_TILT = new RealVar(Header.MAIN,"INTRINSIC_TILT",122);
  public final static ECATVar WOBBLE_SPEED = new ShortVar(Header.MAIN,"WOBBLE_SPEED",126);
  public final static ECATVar TRANSM_SOURCE_TYPE = new ShortVar(Header.MAIN,"TRANSM_SOURCE_TYPE",128);
  public final static ECATVar DISTANCE_SCANNED = new RealVar(Header.MAIN,"DISTANCE_SCANNED",130);
  public final static ECATVar TRANSAXIAL_FOV = new RealVar(Header.MAIN,"TRANSAXIAL_FOV",134);
  public final static ECATVar ANGULAR_COMPRESSION = new ShortVar(Header.MAIN,"ANGULAR_COMPRESSION",138);
  public final static ECATVar COIN_SAMP_MODE = new ShortVar(Header.MAIN,"COIN_SAMP_MODE",140);
  public final static ECATVar AXIAL_SAMP_MODE = new ShortVar(Header.MAIN,"AXIAL_SAMP_MODE",142);
  public final static ECATVar ECAT_CALIBRATION_FACTOR = new RealVar(Header.MAIN,"ECAT_CALIBRATION_FACTOR",144);
  public final static ECATVar CALIBRATION_UNITS = new ShortVar(Header.MAIN,"CALIBRATION_UNITS",148);
  public final static ECATVar CALIBRATION_UNITS_LABEL = new ShortVar(Header.MAIN,"CALIBRATION_UNITS_LABEL",150);
  public final static ECATVar COMPRESSION_CODE = new ShortVar(Header.MAIN,"COMPRESSION_CODE",152);
  public final static ECATVar STUDY_TYPE = new CharVar(Header.MAIN,"STUDY_TYPE",154,12);
  public final static ECATVar PATIENT_ID = new CharVar(Header.MAIN,"PATIENT_ID",166,16);
  public final static ECATVar PATIENT_NAME = new CharVar(Header.MAIN,"PATIENT_NAME",182,32);
  public final static ECATVar PATIENT_SEX = new CharVar(Header.MAIN,"PATIENT_SEX",214,1);
  public final static ECATVar PATIENT_DEXTERITY = new CharVar(Header.MAIN,"PATIENT_DEXTERITY",215,1);
  public final static ECATVar PATIENT_AGE = new RealVar(Header.MAIN,"PATIENT_AGE",216);
  public final static ECATVar PATIENT_HEIGHT = new RealVar(Header.MAIN,"PATIENT_HEIGHT",220);
  public final static ECATVar PATIENT_WEIGHT = new RealVar(Header.MAIN,"PATIENT_WEIGHT",224);
  public final static ECATVar PATIENT_BIRTH_DATE = new IntVar(Header.MAIN,"PATIENT_BIRTH_DATE",228);
  public final static ECATVar PHYSICIAN_NAME = new CharVar(Header.MAIN,"PHYSICIAN_NAME",232,32);
  public final static ECATVar OPERATOR_NAME = new CharVar(Header.MAIN,"OPERATOR_NAME",264,32);
  public final static ECATVar STUDY_DESCRIPTION = new CharVar(Header.MAIN,"STUDY_DESCRIPTION",296,32);
  public final static ECATVar ACQUISITION_TYPE = new ShortVar(Header.MAIN,"ACQUISITION_TYPE",328);
  public final static ECATVar PATIENT_ORIENTATION = new ShortVar(Header.MAIN,"PATIENT_ORIENTATION",330);
  public final static ECATVar FACILITY_NAME = new CharVar(Header.MAIN,"FACILITY_NAME",332,20);
  public final static ECATVar NUM_PLANES = new ShortVar(Header.MAIN,"NUM_PLANES",352);
  public final static ECATVar NUM_FRAMES = new ShortVar(Header.MAIN,"NUM_FRAMES",354);
  public final static ECATVar NUM_GATES = new ShortVar(Header.MAIN,"NUM_GATES",356);
  public final static ECATVar NUM_BED_POS = new ShortVar(Header.MAIN,"NUM_BED_POS",358);
  public final static ECATVar INIT_BED_POSITION = new RealVar(Header.MAIN,"INIT_BED_POSITION",360);
  public final static ECATVar BED_POSITION = new RealArray(Header.MAIN,"BED_POSITION",364,15);
  public final static ECATVar PLANE_SEPARATION = new RealVar(Header.MAIN,"PLANE_SEPARATION",424);
  public final static ECATVar LWR_SCTR_THRES = new ShortVar(Header.MAIN,"LWR_SCTR_THRES",428);
  public final static ECATVar LWR_TRUE_THRES = new ShortVar(Header.MAIN,"LWR_TRUE_THRES",430);
  public final static ECATVar UPR_TRUE_THRES = new ShortVar(Header.MAIN,"UPR_TRUE_THRES",432);
  public final static ECATVar USER_PROCESS_CODE = new CharVar(Header.MAIN,"USER_PROCESS_CODE",434,10);
  public final static ECATVar ACQUISITION_MODE = new ShortVar(Header.MAIN,"ACQUISITION_MODE",444);
  public final static ECATVar BIN_SIZE = new RealVar(Header.MAIN,"BIN_SIZE",446);
  public final static ECATVar BRANCHING_FRACTION = new RealVar(Header.MAIN,"BRANCHING_FRACTION",450);
  public final static ECATVar DOSE_START_TIME = new DateTimeVar(Header.MAIN,"DOSE_START_TIME",454);
  public final static ECATVar DOSAGE = new RealVar(Header.MAIN,"DOSAGE",458);
  public final static ECATVar WELL_COUNTER_CORR_FACTOR = new RealVar(Header.MAIN,"WELL_COUNTER_CORR_FACTOR",462);
  public final static ECATVar DATA_UNITS = new CharVar(Header.MAIN,"DATA_UNITS",466,32);
  public final static ECATVar SEPTA_STATE = new ShortVar(Header.MAIN,"SEPTA_STATE",498);
  public final static ECATVar MAIN_CTI_FILL = new ShortArray(Header.MAIN,"FILL",500,6);
  
  // matrix image file subheader
  public final static ECATVar DATA_TYPE = new ShortVar(Header.IMAGE,"DATA_TYPE",0);
  public final static ECATVar NUM_DIMENSIONS = new ShortVar(Header.IMAGE,"NUM_DIMENSIONS",2);
  public final static ECATVar X_DIMENSION = new ShortVar(Header.IMAGE,"X_DIMENSION",4);
  public final static ECATVar Y_DIMENSION = new ShortVar(Header.IMAGE,"Y_DIMENSION",6);
  public final static ECATVar Z_DIMENSION = new ShortVar(Header.IMAGE,"Z_DIMENSION",8);
  public final static ECATVar X_OFFSET = new RealVar(Header.IMAGE,"X_OFFSET",10);
  public final static ECATVar Y_OFFSET = new RealVar(Header.IMAGE,"Y_OFFSET",14);
  public final static ECATVar Z_OFFSET = new RealVar(Header.IMAGE,"Z_OFFSET",18);
  public final static ECATVar RECON_ZOOM = new RealVar(Header.IMAGE,"RECON_ZOOM",22);
  public final static ECATVar SCALE_FACTOR = new RealVar(Header.IMAGE,"SCALE_FACTOR",26);
  public final static ECATVar IMAGE_MIN = new ShortVar(Header.IMAGE,"IMAGE_MIN",30);
  public final static ECATVar IMAGE_MAX = new ShortVar(Header.IMAGE,"IMAGE_MAX",32);
  public final static ECATVar X_PIXEL_SIZE = new RealVar(Header.IMAGE,"X_PIXEL_SIZE",34);
  public final static ECATVar Y_PIXEL_SIZE = new RealVar(Header.IMAGE,"Y_PIXEL_SIZE",38);
  public final static ECATVar Z_PIXEL_SIZE = new RealVar(Header.IMAGE,"Z_PIXEL_SIZE",42);
  public final static ECATVar FRAME_DURATION = new IntVar(Header.IMAGE,"FRAME_DURATION",46);
  public final static ECATVar FRAME_START_TIME = new IntVar(Header.IMAGE,"FRAME_START_TIME",50);
  public final static ECATVar FILTER_CODE = new ShortVar(Header.IMAGE,"FILTER_CODE",54);
  public final static ECATVar X_RESOLUTION = new RealVar(Header.IMAGE,"X_RESOLUTION",56);
  public final static ECATVar Y_RESOLUTION = new RealVar(Header.IMAGE,"Y_RESOLUTION",60);
  public final static ECATVar Z_RESOLUTION = new RealVar(Header.IMAGE,"Z_RESOLUTION",64);
  public final static ECATVar NUM_R_ELEMENTS = new RealVar(Header.IMAGE,"NUM_R_ELEMENTS",68);
  public final static ECATVar NUM_ANGLES = new RealVar(Header.IMAGE,"NUM_ANGLES",72);
  public final static ECATVar Z_ROTATION_ANGLE = new RealVar(Header.IMAGE,"Z_ROTATION_ANGLE",76);
  public final static ECATVar DECAY_CORR_FCTR = new RealVar(Header.IMAGE,"DECAY_CORR_FCTR",80);
  public final static ECATVar PROCESSING_CODE = new IntVar(Header.IMAGE,"PROCESSING_CODE",84);
  public final static ECATVar GATE_DURATION = new IntVar(Header.IMAGE,"GATE_DURATION",88);
  public final static ECATVar R_WAVE_OFFSET = new IntVar(Header.IMAGE,"R_WAVE_OFFSET",92);
  public final static ECATVar NUM_ACCEPTED_BEATS = new IntVar(Header.IMAGE,"NUM_ACCEPTED_BEATS",96);
  public final static ECATVar FILTER_CUTOFF_FREQUENCY = new RealVar(Header.IMAGE,"FILTER_CUTOFF_FREQUENCY",100);
  @Deprecated
  public final static ECATVar FILTER_RESOLUTION = new RealVar(Header.IMAGE,"FILTER_RESOLUTION",104);
  @Deprecated
  public final static ECATVar FILTER_RAMP_SLOPE = new RealVar(Header.IMAGE,"FILTER_RAMP_SLOPE",108);
  @Deprecated
  public final static ECATVar FILTER_ORDER = new ShortVar(Header.IMAGE,"FILTER_ORDER",112);
  @Deprecated
  public final static ECATVar FILTER_SCATTER_FRACTION = new RealVar(Header.IMAGE,"FILTER_SCATTER_FRACTION",114);
  @Deprecated
  public final static ECATVar FILTER_SCATTER_SLOPE = new RealVar(Header.IMAGE,"FILTER_SCATTER_SLOPE",118);
  public final static ECATVar ANNOTATION = new CharVar(Header.IMAGE,"ANNOTATION",122,40);
  public final static ECATVar MT_1_1 = new RealVar(Header.IMAGE,"MT_1_1",162);
  public final static ECATVar MT_1_2 = new RealVar(Header.IMAGE,"MT_1_2",166);
  public final static ECATVar MT_1_3 = new RealVar(Header.IMAGE,"MT_1_3",170);
  public final static ECATVar MT_2_1 = new RealVar(Header.IMAGE,"MT_2_1",174);
  public final static ECATVar MT_2_2 = new RealVar(Header.IMAGE,"MT_2_2",178);
  public final static ECATVar MT_2_3 = new RealVar(Header.IMAGE,"MT_2_3",182);
  public final static ECATVar MT_3_1 = new RealVar(Header.IMAGE,"MT_3_1",186);
  public final static ECATVar MT_3_2 = new RealVar(Header.IMAGE,"MT_3_2",190);
  public final static ECATVar MT_3_3 = new RealVar(Header.IMAGE,"MT_3_3",194);
  public final static ECATVar RFILTER_CUTOFF = new RealVar(Header.IMAGE,"RFILTER_CUTOFF",198);
  public final static ECATVar RFILTER_RESOLUTION = new RealVar(Header.IMAGE,"RFILTER_RESOLUTION",202);
  public final static ECATVar RFILTER_CODE = new ShortVar(Header.IMAGE,"RFILTER_CODE",206);
  public final static ECATVar RFILTER_ORDER = new ShortVar(Header.IMAGE,"RFILTER_ORDER",208);
  public final static ECATVar ZFILTER_CUTOFF = new RealVar(Header.IMAGE,"ZFILTER_CUTOFF",210);
  public final static ECATVar ZFILTER_RESOLUTION = new RealVar(Header.IMAGE,"ZFILTER_RESOLUTION",214);
  public final static ECATVar ZFILTER_CODE = new ShortVar(Header.IMAGE,"ZFILTER_CODE",218);
  public final static ECATVar ZFILTER_ORDER = new ShortVar(Header.IMAGE,"ZFILTER_ORDER",220);
  public final static ECATVar MT_1_4 = new RealVar(Header.IMAGE,"MT_1_4",222);
  public final static ECATVar MT_2_4 = new RealVar(Header.IMAGE,"MT_2_4",226);
  public final static ECATVar MT_3_4 = new RealVar(Header.IMAGE,"MT_3_4",230);
  public final static ECATVar SCATTER_TYPE = new ShortVar(Header.IMAGE,"SCATTER_TYPE",234);
  public final static ECATVar RECON_TYPE = new ShortVar(Header.IMAGE,"RECON_TYPE",236);
  public final static ECATVar RECON_VIEWS = new ShortVar(Header.IMAGE,"RECON_VIEWS",238);
  public final static ECATVar IMAGE_CTI_FILL = new ShortArray(Header.IMAGE,"FILL",240,87);
  public final static ECATVar IMAGE_USER_FILL = new ShortArray(Header.IMAGE,"FILL",414,48);
  
  // Not actually an ECAT variable, but rather a property of the standard
  public final static ECATVar PIXEL_SIZE_UNITS = new Constant(Header.IMAGE, "pixel size units", "cm");
  
  public static final class AcquisitionType {
    private final short type;
    private final String name;
    
    private AcquisitionType(final int type, final String name) {
      this.type = (short)type;
      this.name = name;
    }
    
    public String toString() {
      return name + " (" + type + ")";
    }
    
    public static final AcquisitionType UNDEFINED = new AcquisitionType(0, "Undefined");
    public static final AcquisitionType BLANK = new AcquisitionType(1, "Blank");
    public static final AcquisitionType TRANSMISSION = new AcquisitionType(2, "Transmission");
    public static final AcquisitionType STATIC_EMISSION = new AcquisitionType(3, "Static emission");
    public static final AcquisitionType DYNAMIC_EMISSION = new AcquisitionType(4, "Dynamic emission");
    public static final AcquisitionType GATED_EMISSION = new AcquisitionType(5, "Gated emission");
    public static final AcquisitionType TRANSMISSION_RECTILINEAR = new AcquisitionType(6, "Transmission rectilinear");
    public static final AcquisitionType EMISSION_RECTILINEAR = new AcquisitionType(7, "Emission rectilinear");
    
    private final static AcquisitionType[] TYPES = {
	UNDEFINED, BLANK, TRANSMISSION, STATIC_EMISSION, DYNAMIC_EMISSION, GATED_EMISSION,
	TRANSMISSION_RECTILINEAR, EMISSION_RECTILINEAR
    };
    
    public final static AcquisitionType getInstance(final short type) {
      return TYPES[type];
    }
  }
}