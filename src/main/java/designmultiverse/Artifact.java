package designmultiverse;

/**
 *
 * @author leningzi
 */
public class Artifact extends SliceElement {
    private String path;
    private byte[] content;

    public Artifact(String path, byte[] content) {
        this.path = path;
        this.content = content;
    }

    public String getPath() {
        return path;
    }

    public byte[] getContent() {
        return content;
    }

    public String getName() {
        return path.substring(path.lastIndexOf("/") + 1);
    }
}
