package DBMS;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;

public class BitmapIndex implements Serializable {

    private ArrayList<String> bitmap;
    private HashMap<String,String> key;


    public BitmapIndex(HashMap key, ArrayList<String> bitmap) {
        this.bitmap =bitmap;
        this.key = key;
    }

    public HashMap<String, String> getKey() {
        return key;
    }
}