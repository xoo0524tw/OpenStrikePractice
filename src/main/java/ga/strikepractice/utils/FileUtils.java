package ga.strikepractice.utils;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public class FileUtils {

    public static void deleteRecursively(Path var0) throws java.io.IOException {
        if (Files.isDirectory(var0, LinkOption.NOFOLLOW_LINKS)) {
            DirectoryStream var1 = Files.newDirectoryStream(var0);
            try {
                for (Path var3 : (Iterable<Path>) (var1)) {
                    deleteRecursively(var3);
                }
            } catch (Throwable var5) {
                if (var1 != null) {
                    try {
                        var1.close();
                    } catch (Throwable var4) {
                        var5.addSuppressed(var4);
                    }
                }
                throw var5;
            }
            if (var1 != null) {
                var1.close();
            }
        }
        Files.delete(var0);
    }
}
