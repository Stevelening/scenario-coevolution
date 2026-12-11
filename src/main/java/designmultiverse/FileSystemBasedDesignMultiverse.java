package designmultiverse;

/**
 *
 * @author leningzi
 */
public class FileSystemBasedDesignMultiverse extends DesignMultiverse {
    public FileSystemBasedDesignMultiverse(String directoryPath) {
        super();
        
        setName(getNameFromPath(directoryPath));

        // Browse the directory and extract slices.
        // This way, we can "automatically" generate the slices and everything else from the content of the "mapping file".
    }

    private String getNameFromPath(String path) {
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path.substring(path.lastIndexOf("/") + 1);
    }
}
