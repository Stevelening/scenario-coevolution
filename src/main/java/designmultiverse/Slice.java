package designmultiverse;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 *
 * @author leningzi
 */
public class Slice {
    private String id;
    private String commitHash;
    private List<SliceElement> sliceElements;

    public Slice(String id, String commitHash) {
        this.id = id;
        this.commitHash = commitHash;
        this.sliceElements = new ArrayList<>();
    }

    public Slice(String id, String commitHash, List<SliceElement> sliceElements) {
        this.id = id;
        this.commitHash = commitHash;
        this.sliceElements = new ArrayList<>(sliceElements);
    }

    public String getId() {
        return id;
    }

    public String getCommitHash() {
        return commitHash;
    }

    public List<SliceElement> getSliceElements() {
        return Collections.unmodifiableList(sliceElements);
    }
}