package com.tvd12.ezyfox.util;

import com.tvd12.ezyfox.builder.EzyBuilder;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static com.tvd12.ezyfox.util.EzyReturner.returnNotNull;

public class EzyFolderTreePrinter {

    protected boolean pretty;
    protected boolean printFile;
    protected String tabsString;
    protected String branchString;
    protected String verticalSymbol;

    protected EzyFolderTreePrinter(Builder builder) {
        this.pretty = builder.pretty;
        this.printFile = builder.printFile;
        this.tabsString = builder.printTabs();
        this.branchString = builder.printBranch();
        this.verticalSymbol = builder.verticalSymbol;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String print(File folder) {
        EzyFile root = new EzyFile(folder);
        visitFile(root, folder);
        StringBuilder sb = new StringBuilder();
        print(root, sb);
        return sb.toString();
    }

    private void print(EzyFile root, StringBuilder sb) {
        Deque<EzyFile> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            EzyFile file = stack.pop();
            String first = file.getParent() != null ? branchString : "";
            sb.append(printIndents(file))
                .append(first)
                .append(file.getName())
                .append(file.isFile() ? "" : "/")
                .append("\n");
            List<EzyFile> children = file.getChildren();
            for (int i = children.size() - 1; i >= 0; --i) {
                stack.push(children.get(i));
            }
        }
    }

    private String printIndents(EzyFile file) {
        List<String> strings = new ArrayList<>();
        EzyFile parent = file.getParent();
        while (parent != null) {
            boolean vertical = pretty && parent.isLastFileInFolder();
            strings.add((vertical ? "" : verticalSymbol) + tabsString);
            parent = parent.getParent();
        }
        StringBuilder sb = new StringBuilder();
        for (int i = strings.size() - 1; i >= 0; --i) {
            sb.append(strings.get(i));
        }
        return sb.toString();
    }

    private void visitFile(EzyFile root, File folder) {
        if (folder.isFile()) {
            if (printFile) {
                EzyFile item = new EzyFile(folder);
                item.setParent(root);
            }
            return;
        }
        Deque<EzyFile> parents = new ArrayDeque<>();
        Deque<File> folders = new ArrayDeque<>();
        parents.push(root);
        folders.push(folder);
        while (!folders.isEmpty()) {
            EzyFile parent = parents.pop();
            File[] files = returnNotNull(folders.pop().listFiles(), new File[0]);
            for (int i = 0; i < files.length; ++i) {
                boolean isFile = files[i].isFile();
                if (isFile && !printFile) {
                    continue;
                }
                EzyFile item = new EzyFile(files[i]);
                item.setParent(parent);
                item.setLastFileInFolder(i == files.length - 1);
                if (!isFile) {
                    parents.push(item);
                    folders.push(files[i]);
                }
            }
        }
    }

    public static class Builder implements EzyBuilder<EzyFolderTreePrinter> {
        protected int tabSize = 2;
        protected boolean pretty = true;
        protected boolean printFile = true;
        protected String verticalSymbol = "|";
        protected String horizontalSymbol = "-";
        protected String intersectionSymbol = "+";

        public Builder tabSize(int tabSize) {
            this.tabSize = tabSize;
            return this;
        }

        public Builder pretty(boolean pretty) {
            this.pretty = pretty;
            return this;
        }

        public Builder printFile(boolean printFile) {
            this.printFile = printFile;
            return this;
        }

        public Builder verticalSymbol(String verticalSymbol) {
            this.verticalSymbol = verticalSymbol;
            return this;
        }

        public Builder horizontalSymbol(String horizontalSymbol) {
            this.horizontalSymbol = horizontalSymbol;
            return this;
        }

        public Builder intersectionSymbol(String intersectionSymbol) {
            this.intersectionSymbol = intersectionSymbol;
            return this;
        }

        @Override
        public EzyFolderTreePrinter build() {
            return new EzyFolderTreePrinter(this);
        }

        private String printTabs() {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < tabSize; ++i) {
                builder.append(" ");
            }
            return builder.toString();
        }

        private String printBranch() {
            StringBuilder builder = new StringBuilder(intersectionSymbol);
            for (int i = 0; i < tabSize; ++i) {
                builder.append(horizontalSymbol);
            }
            return builder.toString();
        }
    }

    @Getter
    private static class EzyFile {

        private final String name;
        private final boolean file;
        private EzyFile parent;
        @Setter
        private boolean lastFileInFolder = true;
        private final List<EzyFile> children = new ArrayList<>();

        public EzyFile(File file) {
            this.file = file.isFile();
            this.name = file.getName();
        }

        public void setParent(EzyFile parent) {
            if (!parent.isFile()) {
                parent.addChild(this);
            }
            this.parent = parent;
        }

        public void addChild(EzyFile child) {
            this.children.add(child);
        }
    }
}
