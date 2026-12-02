package com.tcc.iap2;
// Compile-only: names and signatures of the head unit's classes, which the unit supplies at run time. No code; never packaged.
public class Iap2NotiMsg {
    public Iap2ObjGroup getItemGroup() { throw new RuntimeException(); }
    public class Iap2ObjGroup {
        public int getItemCnt() { throw new RuntimeException(); }
        public Iap2ObjItem getObjItem(int index) { throw new RuntimeException(); }
    }
    public class Iap2ObjItem {
        public int getItemId() { throw new RuntimeException(); }
        public int getItemParamType() { throw new RuntimeException(); }
        public int getItemObjCount() { throw new RuntimeException(); }
        public int[] getItemIntArray() { throw new RuntimeException(); }
        public long[] getItemLongArray() { throw new RuntimeException(); }
        public String[] getItemStringArray() { throw new RuntimeException(); }
        public byte[] getItemByteArray() { throw new RuntimeException(); }
        public Iap2ObjGroup[] getItemGroupArray() { throw new RuntimeException(); }
    }
}
