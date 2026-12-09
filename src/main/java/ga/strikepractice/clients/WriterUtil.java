package ga.strikepractice.clients;

import com.google.common.base.Charsets;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

public final class WriterUtil {

    public static byte[] writeString(String var0) throws java.io.IOException {
        ByteArrayOutputStream var1 = new ByteArrayOutputStream();
        byte[] var2 = var0.getBytes(Charsets.UTF_8);
        var1.write(writeVarInt(var2.length));
        var1.write(var2);
        var1.close();
        return var1.toByteArray();
    }

    public static byte[] writeVarInt(int var0) throws java.io.IOException {
        ByteArrayOutputStream var1 = new ByteArrayOutputStream();
        while ((var0 & -128) != 0) {
            var1.write(var0 & 127 | 128);
            var0 >>>= 7;
        }
        var1.write(var0);
        var1.close();
        return var1.toByteArray();
    }

    public static byte[] writeInt(int var0) throws java.io.IOException {
        ByteArrayOutputStream var1 = new ByteArrayOutputStream();
        DataOutputStream var2 = new DataOutputStream(var1);
        var2.writeInt(var0);
        var2.close();
        var1.close();
        return var1.toByteArray();
    }

    public static byte[] writeLong(long var0) throws java.io.IOException {
        ByteArrayOutputStream var2 = new ByteArrayOutputStream();
        DataOutputStream var3 = new DataOutputStream(var2);
        var3.writeLong(var0);
        var3.close();
        var2.close();
        return var2.toByteArray();
    }
}
