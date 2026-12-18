package DBMS;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;

public class DBApp
{
	static int dataPageSize = 2;


	public static void createTable(String tableName, String[] columnsNames)
	{
		Table t = new Table(tableName, columnsNames);
		FileManager.storeTable(tableName, t);
	}

	public static void insert(String tableName, String[] record)
	{
		Table t = FileManager.loadTable(tableName);
		t.insert(record);

		FileManager.storeTable(tableName, t);
		for (int i = 0; i < t.getColumnsNames().length; i++) {
			if(FileManager.loadTableIndex(tableName,t.getColumnsNames()[i])!=null){
			createBitMapIndex(tableName,t.getColumnsNames()[i]);}
		}

	}

	public static ArrayList<String []> select(String tableName)
	{
		Table t = FileManager.loadTable(tableName);
		ArrayList<String []> res = t.select();
		FileManager.storeTable(tableName, t);
		return res;
	}

	public static ArrayList<String []> select(String tableName, int pageNumber, int recordNumber)
	{
		Table t = FileManager.loadTable(tableName);
		ArrayList<String []> res = t.select(pageNumber, recordNumber);
		FileManager.storeTable(tableName, t);
		return res;
	}

	public static ArrayList<String []> select(String tableName, String[] cols, String[] vals)
	{
		Table t = FileManager.loadTable(tableName);
		ArrayList<String []> res = t.select(cols, vals);
		FileManager.storeTable(tableName, t);
		return res;
	}

	public static String getFullTrace(String tableName)
	{
		Table t = FileManager.loadTable(tableName);
		String res = t.getFullTrace();
		return res;
	}

	public static String getLastTrace(String tableName)
	{
		Table t = FileManager.loadTable(tableName);
		String res = t.getLastTrace();
		return res;
	}
	public static ArrayList<String []> validateRecords(String TableName){

		Table t = FileManager.loadTable(TableName);
		ArrayList<String[]> missingRecords = new ArrayList<>();
int c=0;
		for (int i = 0; i < t.getPageCount(); i++) {
			Page page = FileManager.loadTablePage(TableName, i);
			if (page == null) {
				for (int j = dataPageSize*i; j <dataPageSize*i+dataPageSize ; j++) {
					if(j<t.getrecordscount())
					missingRecords.add(t.getrecords().get(j));
					c++;
				}

			}
		}
		t.getTrace().add("Validating records "+missingRecords.size()+" records missing.");
		FileManager.storeTable(TableName, t);

		return missingRecords;}
	public static void recoverRecords(String tableName,
									  ArrayList<String[]> missing){
		Table t = FileManager.loadTable(tableName);
int k=0;
int [] missingpages;
if(missing.size()%dataPageSize==0){
missingpages=new int[missing.size()/dataPageSize];}
else{
	missingpages=new int[missing.size()/dataPageSize+1];}

int c=0;
		for (int i = 0; i < t.getPageCount(); i++) {
			Page page = FileManager.loadTablePage(tableName, i);
			if (page == null) {
				if(c<missingpages.length)
				missingpages[c]=i;
				c++;
				Page p = new Page();
				for (int j = 0; j < dataPageSize; j++) {
					if(k!= missing.size()){
					p.insert(missing.get(k));
					k++;}
				}
				FileManager.storeTablePage(tableName, i, p);

			}
		}
		t.getTrace().add("Recovering "+missing.size()+" records in pages: "+ Arrays.toString(missingpages));
		FileManager.storeTable(tableName, t);
	}

	public static void createBitMapIndex(String tableName, String
			colName){
		long startTime = System.currentTimeMillis();
		Table t = FileManager.loadTable(tableName);

		ArrayList<String> bitmap = new ArrayList<>();
		int j=0;
		for (int i = 0; i < t.getColumnsNames().length; i++) {
			if(t.getColumnsNames()[i].equals(colName)){
				j=i;
			}
		}
		String[] vals=new String[t.getrecordscount()];
		for (int i = 0; i < t.getrecordscount(); i++) {
			vals[i]=t.getrecords().get(i)[j];
		}
		HashMap<String, String> valueToBitmap = new HashMap<>();
		for (int i = 0; i < vals.length; i++) {
			if (!valueToBitmap.containsKey(vals[i])) {
			StringBuilder bitString = new StringBuilder();
			for (int k = 0; k < t.getrecordscount(); k++) {
				if (vals[k].equals(vals[i])) {
					bitString.append("1");
				} else {
					bitString.append("0");
				}
			}
			valueToBitmap.put(vals[i], bitString.toString());
			bitmap.add(bitString.toString());}
		}

		BitmapIndex i= new BitmapIndex(valueToBitmap,bitmap);
		if(FileManager.storeTableIndex(tableName,colName,i)){
			long stopTime = System.currentTimeMillis();
			if(!t.getIndexedColumns().contains(colName))t.getIndexedColumns().add(colName);
			t.getTrace().add("Index created for column: "+colName+", execution time (mil):"+(stopTime- startTime));
			FileManager.storeTable(tableName, t);
		}
	}
	public static String getValueBits(String tableName, String
			colName, String value){
		BitmapIndex i= FileManager.loadTableIndex(tableName,colName);
		String res = i.getKey().get(value);

		int size=FileManager.loadTable(tableName).getrecords().size();
		String s="";
		if(res==null) {
			for (int j = 0; j < size; j++) {
			s+="0";
		}
		return s;}
		return res;
	}
	public static ArrayList<String []> selectIndex(String tableName, String[] cols, String[] vals) {
		Long startTime = System.currentTimeMillis();
		int count = 0;
		Table t = FileManager.loadTable(tableName);
		BitSet l = new BitSet(FileManager.loadTable(tableName).getrecordscount());
		l.set(0, FileManager.loadTable(tableName).getrecordscount());
		for (int i = 0; i < cols.length; i++) {
			if (FileManager.loadTableIndex(tableName, cols[i]) != null)
				count++;
		}
		if (count == cols.length) {
			ArrayList<BitSet> res = new ArrayList<>();
			for (int i = 0; i < cols.length; i++) {
				String s = getValueBits(tableName, cols[i], vals[i]);
				res.add(stringToBitSet(s));
			}
			for (int i = 0; i < res.size(); i++) {
				l.and(res.get(i));
			}
			ArrayList<String[]> result = new ArrayList<>();
			for (int i = 0; i < t.getrecordscount(); i++) {
				if (l.get(i)) {
					result.add(t.getrecords().get(i));
				}
			}
			long stopTime = System.currentTimeMillis();
			Arrays.sort(cols);
			t.getTrace().add("Select index condition:"+Arrays.toString(cols)+"->"+Arrays.toString(vals)+", Indexed columns: "+Arrays.toString(cols)+", Indexed selection count: "+result.size()+", Final count: "+result.size()+", execution time (mil):"+(stopTime- startTime));
			FileManager.storeTable(tableName, t);
			return result;
		}
		if (count == 0) {

			ArrayList<String []> result=select(tableName, cols, vals);
			long stopTime = System.currentTimeMillis();
			t.getTrace().remove(t.getLastTrace());
			Arrays.sort(cols);
			t.getTrace().add("Select index condition:"+Arrays.toString(cols)+"->"+Arrays.toString(vals)+", Non Indexed: "+Arrays.toString(cols)+", Final count: "+result.size()+", execution time (mil):"+(stopTime- startTime));
			FileManager.storeTable(tableName, t);
			return result;


		}
		String col="";
		int k=0;
		if(count==1){
			ArrayList<String[]> result = new ArrayList<>();
			for (int i = 0; i < cols.length; i++) {
				if(FileManager.loadTableIndex(tableName,cols[i])!=null){
					 col=cols[i];
				k=i;}
			}
			BitmapIndex i= FileManager.loadTableIndex(tableName,col);
			String s = i.getKey().get(vals[k]);
			BitSet b = stringToBitSet(s);
			for (int j = 0; j < t.getrecordscount(); j++) {
				if (b.get(j)) {
					result.add(t.getrecords().get(j));
				}
			}
			String[] nonIndexedCols = Arrays.stream(cols)
					.filter(colp -> FileManager.loadTableIndex(tableName, colp) == null)
					.toArray(String[]::new);

			String[] nonIndexedVals = new String[nonIndexedCols.length];
			for (int p = 0; p < nonIndexedCols.length; p++) {
				for (int j = 0; j < cols.length; j++) {
					if (nonIndexedCols[p].equals(cols[j])) {
						nonIndexedVals[p] = vals[j];
						break;
					}
				}
			}
			String [] po=t.fixCond(nonIndexedCols, nonIndexedVals);
			ArrayList<String[]> newresult= new ArrayList<>();
			for (int a = 0; a < result.size(); a++) {
				boolean flag = true;
				for (int b1 = 0; b1 < po.length; b1++) {
					if (po[b1] != null) {
						if (!po[b1].equals(result.get(a)[b1])) {
							flag = false;
							break;
						}
					}
				}
				if (flag) {
					newresult.add(result.get(a));
				}
			}
			long stopTime = System.currentTimeMillis();
			Arrays.sort(nonIndexedCols);
t.getTrace().add("Select index condition:"+Arrays.toString(cols)+"->"+Arrays.toString(vals)+", Indexed columns: ["+col+"], Indexed selection count: "+result.size()+", Non Indexed: "+Arrays.toString(nonIndexedCols)+", Final count: "+newresult.size()+", execution time (mil):"+(stopTime- startTime));
			FileManager.storeTable(tableName, t);
			return newresult;
		}
		if(count>1){
			ArrayList<String[]> result = new ArrayList<>();
			ArrayList<BitSet> res= new ArrayList<>();
			String [] cols1=new String[count];
			String [] vals1=new String[count];
			for (int i = 0; i < cols.length; i++) {
				if(FileManager.loadTableIndex(tableName,cols[i])!=null){
					cols1[k]=cols[i];
					vals1[k]=vals[i];
				k++;}
			}
			for (int i = 0; i < cols1.length ; i++) {
				String s = getValueBits(tableName, cols1[i], vals1[i]);
				res.add(stringToBitSet(s));
			}
			for (int i = 0; i < res.size(); i++) {
				l.and(res.get(i));
			}

			for (int i = 0; i < t.getrecordscount(); i++) {
				if (l.get(i)) {
					result.add(t.getrecords().get(i));
				}
			}
			String[] nonIndexedCols = Arrays.stream(cols)
					.filter(colp -> FileManager.loadTableIndex(tableName, colp) == null)
					.toArray(String[]::new);

			String[] nonIndexedVals = new String[nonIndexedCols.length];
			for (int p = 0; p < nonIndexedCols.length; p++) {
				for (int j = 0; j < cols.length; j++) {
					if (nonIndexedCols[p].equals(cols[j])) {
						nonIndexedVals[p] = vals[j];
						break;
					}
				}
			}
			String [] po=t.fixCond(nonIndexedCols, nonIndexedVals);
			ArrayList<String[]> newresult= new ArrayList<>();
			for (int a = 0; a < result.size(); a++) {
				boolean flag = true;
				for (int b1 = 0; b1 < po.length; b1++) {
					if (po[b1] != null) {
						if (!po[b1].equals(result.get(a)[b1])) {
							flag = false;
							break;
						}
					}
				}
				if (flag) {
					newresult.add(result.get(a));
				}
			}
			long stopTime = System.currentTimeMillis();
			Arrays.sort(nonIndexedCols);
			t.getTrace().add("Select index condition:"+Arrays.toString(cols)+"->"+Arrays.toString(vals)+", Indexed columns: "+Arrays.toString(cols1)+", Indexed selection count: "+result.size()+", Non Indexed: "+Arrays.toString(nonIndexedCols)+", Final count: "+newresult.size()+", execution time (mil):"+(stopTime- startTime));
			FileManager.storeTable(tableName, t);
			return newresult;
		}
	return null;}
	public static BitSet stringToBitSet(String binaryString) {
		BitSet bitSet = new BitSet(binaryString.length());
		for (int i = 0; i < binaryString.length(); i++) {
			if (binaryString.charAt(i) == '1') {
				bitSet.set(i);
			}
		}
		return bitSet;
	}


	public static void main(String []args) throws IOException
	{
		FileManager.reset();
		String[] cols = {"id","name","major","semester","gpa"};
		createTable("student", cols);
		String[] r1 = {"1", "stud1", "CS", "5", "0.9"};
		insert("student", r1);
		String[] r2 = {"2", "stud2", "BI", "7", "1.2"};
		insert("student", r2);
		String[] r3 = {"3", "stud3", "CS", "2", "2.4"};
		insert("student", r3);
		String[] r4 = {"4", "stud4", "CS", "9", "1.2"};
		insert("student", r4);
		String[] r5 = {"5", "stud5", "BI", "4", "3.5"};
		insert("student", r5);
//////// This is the code used to delete pages from the table
		System.out.println("File Manager trace before deleting pages: "+FileManager.trace());
				String path = FileManager.class.getResource("FileManager.class").toString();
		File directory = new File(path.substring(6,path.length()-17) +
				File.separator
				+ "Tables//student" + File.separator);
		File[] contents = directory.listFiles();
		int[] pageDel = {0,2};
		for(int i=0;i<pageDel.length;i++)
		{
			contents[pageDel[i]].delete();
		}
		////////End of deleting pages code

		System.out.println("File Manager trace after deleting pages: "+FileManager.trace());
				ArrayList<String[]> tr = validateRecords("student");
		System.out.println("Missing records count: "+tr.size());
		recoverRecords("student", tr);
		System.out.println("--------------------------------");
		System.out.println("Recovering the missing records.");
		tr = validateRecords("student");
		System.out.println("Missing record count: "+tr.size());
		System.out.println("File Manager trace after recovering missing records: "+FileManager.trace());
				System.out.println("--------------------------------");
		System.out.println("Full trace of the table: ");
		System.out.println(getFullTrace("student"));


	}

}
