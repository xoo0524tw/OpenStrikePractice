package ga.strikepractice.clients;

import com.google.common.base.Charsets;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

public final class WriterUtil {
    public static byte[] writeString(String text) throws java.io.IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bytes = text.getBytes(Charsets.UTF_8);
        byteArrayOutputStream.write(writeVarInt(bytes.length));
        byteArrayOutputStream.write(bytes);
        byteArrayOutputStream.close();
        return byteArrayOutputStream.toByteArray();
    }

    public static byte[] writeVarInt(int number) throws java.io.IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        while ((number & -128) != 0) {
            byteArrayOutputStream.write(number & 127 | 128);
            number >>>= 7;
        }
        byteArrayOutputStream.write(number);
        byteArrayOutputStream.close();
        return byteArrayOutputStream.toByteArray();
    }

    public static byte[] writeInt(int number) throws java.io.IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
        dataOutputStream.writeInt(number);
        dataOutputStream.close();
        byteArrayOutputStream.close();
        return byteArrayOutputStream.toByteArray();
    }

    public static byte[] writeLong(long number) throws java.io.IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
        dataOutputStream.writeLong(number);
        dataOutputStream.close();
        byteArrayOutputStream.close();
        return byteArrayOutputStream.toByteArray();
    }
}
