package ga.strikepractice.utils;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public class FileUtils {
    public static void deleteRecursively(Path path) throws java.io.IOException {
        if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            DirectoryStream<Path> directoryStream = Files.newDirectoryStream(path);
            try {
                for (Path currentPath : directoryStream) {
                    deleteRecursively(currentPath);
                }
            } catch (Throwable failure) {
                if (directoryStream != null) {
                    try {
                        directoryStream.close();
                    } catch (Throwable throwable) {
                        if (throwable != failure) {
                            failure.addSuppressed(throwable);
                        }
                    }
                }
                throw failure;
            }
            if (directoryStream != null) {
                directoryStream.close();
            }
        }
        Files.delete(path);
    }
}
