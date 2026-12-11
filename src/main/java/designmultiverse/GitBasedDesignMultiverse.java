package designmultiverse;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.revwalk.*;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.util.io.DisabledOutputStream;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;

/**
 *
 * @author leningzi
 */
public class GitBasedDesignMultiverse extends DesignMultiverse {
    public GitBasedDesignMultiverse(String repositoryPath) throws Exception {
        super();
        
        setName(getNameFromPath(repositoryPath));

        extractSlices(repositoryPath);
    }

    private void extractSlices(String repositoryPath) throws Exception {
        // Retrieve the tags from the Git repository
        Collection<Ref> tags = Git.lsRemoteRepository().setRemote(repositoryPath).setTags(true).setHeads(false).call();

        // Map commit hashes to their corresponding slices
        Map<String, Slice> slicesByCommit = new HashMap<>();

        try (Git git = Git.init().setBare(true).setDirectory(new File("target/repository.git")).call()) {
            
            Repository repo = git.getRepository();

            // Fetch all remote tags
            git.fetch().setRemote(repositoryPath).setRefSpecs(new RefSpec("+refs/tags/*:refs/tags/*")).call();

            for (Ref tag : tags) {
                String tagName = tag.getName().substring("refs/tags/".length());

                // Resolve annotated or lightweight tags to their commit
                ObjectId commitId = repo.resolve("refs/tags/" + tagName + "^{commit}");

                String commitHash = commitId.getName();

                Slice slice  = buildSlice(repo, tagName, commitHash);

                addSlice(slice);

                slicesByCommit.put(commitHash, slice);
            }

            // Extract design transitions
            extractDesignTransitions(repo, slicesByCommit);
        }
    }

    private Slice buildSlice(Repository repo, String tagName, String commitHash) throws Exception {
        List<SliceElement> sliceElements = extractSliceElements(repo, commitHash);
        return new Slice(tagName, commitHash, sliceElements);
    }

    private List<SliceElement> extractSliceElements(Repository repo, String commitHash) throws Exception {
        List<SliceElement> sliceElements = new ArrayList<>();

        List<Artifact> artifacts = extractArtifacts(repo, commitHash);

        List<InternalDependency> internalDependencies = extractInternalDependencies(artifacts);

        sliceElements.addAll(artifacts);
        sliceElements.addAll(internalDependencies);

        return sliceElements;
    }

    private List<Artifact> extractArtifacts(Repository repo, String commitHash) throws Exception {
        List<Artifact> artifacts = new ArrayList<>();

        ObjectId commitId = ObjectId.fromString(commitHash);

        try (RevWalk revWalk = new RevWalk(repo)) {

            RevCommit commit = revWalk.parseCommit(commitId);

            try (TreeWalk treeWalk = new TreeWalk(repo)) {

                treeWalk.addTree(commit.getTree());
                treeWalk.setRecursive(true);

                while (treeWalk.next()) {

                    String path = treeWalk.getPathString();

                    ObjectId objectId = treeWalk.getObjectId(0);

                    byte[] content = repo.open(objectId).getBytes();

                    artifacts.add(new Artifact(path, content));
                }
            }
        }

        return artifacts;
    }

    private List<InternalDependency> extractInternalDependencies(List<Artifact> artifacts) {
        List<InternalDependency> dependencies = new ArrayList<>();

        // Map declared class names to their corresponding artifacts
        Map<String, Artifact> artifactMap = new HashMap<>();

        for (Artifact artifact : artifacts) {
            if (!artifact.getPath().endsWith(".java"))
                continue;

            CompilationUnit cu = StaticJavaParser.parse(new String(artifact.getContent(), StandardCharsets.UTF_8));

            for (ClassOrInterfaceDeclaration declaration : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                artifactMap.put(declaration.getNameAsString(), artifact);
            }
        }

        // Extract internal dependencies
        for (Artifact artifact : artifactMap.values()) {

            CompilationUnit cu = StaticJavaParser.parse(new String(artifact.getContent(), StandardCharsets.UTF_8));

            for (ClassOrInterfaceDeclaration declaration : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                // EXTENDS dependencies
                declaration.getExtendedTypes().forEach(type -> {

                    Artifact target = artifactMap.get(type.getNameAsString());

                    if (target != null) {
                        dependencies.add(new InternalDependency(artifact, target, "EXTENDS", ""));
                    }
                });

                // IMPLEMENTS dependencies
                declaration.getImplementedTypes().forEach(type -> {

                    Artifact target = artifactMap.get(type.getNameAsString());

                    if (target != null) {
                        dependencies.add(new InternalDependency(artifact, target, "IMPLEMENTS", ""));
                    }
                });

                // USES dependencies (Attributes)
                declaration.getFields().forEach(field -> {

                    for (VariableDeclarator variable : field.getVariables()) {

                        Set<String> typeNames = new HashSet<>();
                        getTypeNames(variable.getType(), typeNames);

                        for (String typeName : typeNames) {

                            Artifact target = artifactMap.get(typeName);

                            if (target != null && target != artifact) {
                                dependencies.add(new InternalDependency(artifact, target, "USES", variable.getNameAsString()));
                            }
                        }
                    }
                });
            }
        }

        return dependencies;
    }

    private void getTypeNames(Type type, Set<String> typeNames) {

        if (type.isClassOrInterfaceType()) {

            ClassOrInterfaceType classType = type.asClassOrInterfaceType();

            typeNames.add(classType.getNameAsString());

            classType.getTypeArguments().ifPresent(arguments -> {
                arguments.forEach(argument -> getTypeNames(argument, typeNames));
            });
        }
    }

    private void extractDesignTransitions(Repository repo, Map<String, Slice> slicesByCommit) throws Exception {
        try (RevWalk revWalk = new RevWalk(repo)) {

            for (Map.Entry<String, Slice> entry : slicesByCommit.entrySet()) {

                String commitHash = entry.getKey();
                Slice targetSlice = entry.getValue();

                RevCommit commit = revWalk.parseCommit(ObjectId.fromString(commitHash));

                // Find the nearest tagged ancestor(s)
                List<Slice> sourceSlices = findNearestTaggedAncestors(revWalk, commit, slicesByCommit);

                for (Slice sourceSlice : sourceSlices) {
                    List<EvolutionLink> evolutionLinks = extractEvolutionLinks(repo, sourceSlice, targetSlice);

                    DesignTransition transition = new DesignTransition(sourceSlice, targetSlice, evolutionLinks);

                    addDesignTransition(transition);
                }
            }
        }
    }

    private List<Slice> findNearestTaggedAncestors(RevWalk revWalk, RevCommit commit, Map<String, Slice> slicesByCommit) throws Exception {
        List<Slice> nearestSlices = new ArrayList<>();

        Queue<RevCommit> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        // Start with the direct parents
        for (RevCommit parent : commit.getParents()) {
            queue.add(revWalk.parseCommit(parent.getId()));
        }

        while (!queue.isEmpty()) {

            int levelSize = queue.size();

            // Search all commits at the same distance
            for (int i = 0; i < levelSize; i++) {

                RevCommit current = queue.poll();

                String currentHash = current.getId().getName();

                if (!visited.add(currentHash)) {
                    continue;
                }

                Slice slice = slicesByCommit.get(currentHash);

                if (slice != null) {
                    nearestSlices.add(slice);
                } else {
                    // Continue traversing the Git history
                    for (RevCommit parent : current.getParents()) {
                        queue.add(revWalk.parseCommit(parent.getId()));
                    }
                }
            }

            // Stop as soon as the nearest tagged ancestor(s) are found
            if (!nearestSlices.isEmpty()) {
                break;
            }
        }

        return nearestSlices;
    }

    private List<EvolutionLink> extractEvolutionLinks(Repository repo, Slice sourceSlice, Slice targetSlice) throws Exception {
        List<EvolutionLink> evolutionLinks = new ArrayList<>();
        evolutionLinks.addAll(extractArtifactEvolutionLinks(repo, sourceSlice, targetSlice));
        evolutionLinks.addAll(extractInternalDependencyEvolutionLinks(sourceSlice, targetSlice));
        return evolutionLinks;
    }

    private List<EvolutionLink> extractArtifactEvolutionLinks(Repository repo, Slice sourceSlice, Slice targetSlice) throws Exception {
        List<EvolutionLink> evolutionLinks = new ArrayList<>();
        Set<String> processedSourcePaths = new HashSet<>();
        Set<String> processedTargetPaths = new HashSet<>();

        try (RevWalk revWalk = new RevWalk(repo); DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE)) {

            RevCommit sourceCommit = revWalk.parseCommit(ObjectId.fromString(sourceSlice.getCommitHash()));

            RevCommit targetCommit = revWalk.parseCommit(ObjectId.fromString(targetSlice.getCommitHash()));

            diffFormatter.setRepository(repo);
            diffFormatter.setDetectRenames(true);

            List<DiffEntry> diffs = diffFormatter.scan(sourceCommit.getTree(), targetCommit.getTree());

            for (DiffEntry diff : diffs) {

                Artifact source = null;
                Artifact target = null;

                switch (diff.getChangeType()) {

                    case ADD:
                        target = findArtifact(targetSlice, diff.getNewPath());
                        processedTargetPaths.add(diff.getNewPath());
                        break;

                    case DELETE:
                        source = findArtifact(sourceSlice, diff.getOldPath());
                        processedSourcePaths.add(diff.getOldPath());
                        break;

                    case MODIFY:
                    case RENAME:
                        source = findArtifact(sourceSlice, diff.getOldPath());
                        target = findArtifact(targetSlice, diff.getNewPath());
                        processedSourcePaths.add(diff.getOldPath());
                        processedTargetPaths.add(diff.getNewPath());
                        break;

                    default:
                        continue;
                }

                evolutionLinks.add(new EvolutionLink(source, target));
            }
        }

        // Add unchanged artifacts
        for (SliceElement sourceElement : sourceSlice.getSliceElements()) {

            if (!(sourceElement instanceof Artifact sourceArtifact))
                continue;

            if (processedSourcePaths.contains(sourceArtifact.getPath()))
                continue;

            Artifact targetArtifact = findArtifact(targetSlice, sourceArtifact.getPath());

            if (targetArtifact != null && !processedTargetPaths.contains(targetArtifact.getPath())) {

                evolutionLinks.add(new EvolutionLink(sourceArtifact, targetArtifact));

                processedTargetPaths.add(targetArtifact.getPath());
            }
        }

        return evolutionLinks;
    }

    private Artifact findArtifact(Slice slice, String path) {
        return slice.getSliceElements().stream()
                .filter(element -> element instanceof Artifact)
                .map(element -> (Artifact) element)
                .filter(artifact -> artifact.getPath().equals(path))
                .findFirst()
                .orElse(null);
    }

    private List<EvolutionLink> extractInternalDependencyEvolutionLinks(Slice sourceSlice, Slice targetSlice) {
        List<EvolutionLink> evolutionLinks = new ArrayList<>();

        Map<String, InternalDependency> sourceDependencies = getInternalDependencies(sourceSlice);

        Map<String, InternalDependency> targetDependencies = getInternalDependencies(targetSlice);

        // Added and unchanged dependencies
        for (Map.Entry<String, InternalDependency> entry : targetDependencies.entrySet()) {

            InternalDependency source = sourceDependencies.get(entry.getKey());

            evolutionLinks.add(new EvolutionLink(source, entry.getValue()));
        }

        // Deleted dependencies
        for (Map.Entry<String, InternalDependency> entry : sourceDependencies.entrySet()) {

            if (!targetDependencies.containsKey(entry.getKey())) {
                evolutionLinks.add(new EvolutionLink(entry.getValue(), null));
            }
        }

        return evolutionLinks;
    }

    private Map<String, InternalDependency> getInternalDependencies(Slice slice) {
        Map<String, InternalDependency> dependencies = new HashMap<>();

        for (SliceElement element : slice.getSliceElements()) {
            if (element instanceof InternalDependency dependency) {
                dependencies.put(getDependencyKey(dependency), dependency);
            }
        }

        return dependencies;
    }

    // Generate a unique key for each internal dependency
    private String getDependencyKey(InternalDependency dependency) {
        return dependency.getSource().getPath() + "-[" + dependency.getName() + "]->"
                + dependency.getTarget().getPath() + ":"
                + dependency.getType();
    }

    private String getNameFromPath(String path) {
        if (path.endsWith(".git")) {
            path = path.substring(0, path.length() - 4);
        }
        return path.substring(path.lastIndexOf("/") + 1);
    }
}
