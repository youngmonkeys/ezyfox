package com.tvd12.ezyfox.binding.testing;

import com.tvd12.ezyfox.binding.EzyUnmarshaller;
import com.tvd12.ezyfox.binding.annotation.EzyObjectBinding;
import com.tvd12.ezyfox.binding.exception.EzyReadValueException;
import com.tvd12.ezyfox.binding.exception.EzyUnmarshalDepthException;
import com.tvd12.ezyfox.binding.impl.EzySimpleBindingContext;
import com.tvd12.ezyfox.binding.impl.EzySimpleUnmarshaller;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.test.assertion.Asserts;
import com.tvd12.test.reflect.FieldUtil;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class EzySimpleUnmarshallerDepthTest {

    private final EzyUnmarshaller unmarshaller = EzySimpleBindingContext.builder()
        .addClasses(Node.class, TreeNode.class)
        .build()
        .newUnmarshaller();

    private static final int MAX_DEPTH = EzySimpleUnmarshaller.DEFAULT_MAX_DEPTH;
    private static final long SMALL_STACK_SIZE = 512 * 1024;

    @Test
    public void nodesWithinMaxDepthTest() {
        // given
        int depth = MAX_DEPTH - 1;

        // when
        Node node = unmarshaller.unmarshal(newNodes(depth), Node.class);

        // then
        int count = 0;
        for (Node current = node; current != null; current = current.child) {
            Asserts.assertEquals(current.name, "n" + (depth - 1 - count));
            ++count;
        }
        Asserts.assertEquals(count, depth);
    }

    @Test
    public void nodesOverMaxDepthTest() {
        // given
        EzyObject data = newNodes(MAX_DEPTH + 1);

        // when
        Throwable e = Asserts.assertThrows(() -> unmarshaller.unmarshal(data, Node.class));

        // then
        Asserts.assertEqualsType(e, EzyUnmarshalDepthException.class);
        Asserts.assertEquals(e.getMessage(), "unmarshal depth exceeds the limit: " + MAX_DEPTH);
    }

    @Test
    public void treeNodesWithinMaxDepthTest() {
        // given
        int depth = (MAX_DEPTH - 1) / 2;

        // when
        TreeNode node = unmarshaller.unmarshal(newTreeNodes(depth), TreeNode.class);

        // then
        int count = 1;
        TreeNode current = node;
        while (!current.children.isEmpty()) {
            current = current.children.get(0);
            ++count;
        }
        Asserts.assertEquals(count, depth);
    }

    @Test
    public void treeNodesOverMaxDepthTest() {
        // given
        EzyObject data = newTreeNodes(MAX_DEPTH);

        // when
        Throwable e = Asserts.assertThrows(() -> unmarshaller.unmarshal(data, TreeNode.class));

        // then
        Asserts.assertEqualsType(e, EzyUnmarshalDepthException.class);
    }

    @Test
    public void decoderMaxDepthPayloadOnSmallStackIsRejectedTest() throws Exception {
        // given
        EzyObject nodes = newNodes(1000);
        EzyObject treeNodes = newTreeNodes(500);

        // when
        Throwable nodesError = runOnSmallStack(
            () -> unmarshaller.unmarshal(nodes, Node.class)
        );
        Throwable treeNodesError = runOnSmallStack(
            () -> unmarshaller.unmarshal(treeNodes, TreeNode.class)
        );

        // then
        Asserts.assertEqualsType(nodesError, EzyUnmarshalDepthException.class);
        Asserts.assertEqualsType(treeNodesError, EzyUnmarshalDepthException.class);
    }

    @Test
    public void maxDepthPayloadOnSmallStackIsAcceptedTest() throws Exception {
        // given
        EzyObject nodes = newNodes(MAX_DEPTH - 1);
        EzyObject treeNodes = newTreeNodes((MAX_DEPTH - 1) / 2);

        // when
        Throwable nodesError = runOnSmallStack(
            () -> unmarshaller.unmarshal(nodes, Node.class)
        );
        Throwable treeNodesError = runOnSmallStack(
            () -> unmarshaller.unmarshal(treeNodes, TreeNode.class)
        );

        // then
        Asserts.assertNull(nodesError);
        Asserts.assertNull(treeNodesError);
    }

    @Test
    public void wideDataIsNotCountedAsDepthTest() {
        // given
        EzyArray children = EzyEntityFactory.newArray();
        for (int i = 0; i < 10_000; ++i) {
            children.add(newTreeNodes(10));
        }
        EzyObject root = EzyEntityFactory.newObject();
        root.put("name", "root");
        root.put("children", children);

        // when
        TreeNode node = unmarshaller.unmarshal(root, TreeNode.class);

        // then
        Asserts.assertEquals(node.children.size(), 10_000);
    }

    @Test
    public void unmarshallerIsReusableAfterRejectedPayloadTest() {
        // given
        EzyObject tooDeep = newNodes(MAX_DEPTH + 1);
        EzyObject valid = newNodes(10);
        Asserts.assertThrows(() -> unmarshaller.unmarshal(tooDeep, Node.class));

        // when
        Node node = unmarshaller.unmarshal(valid, Node.class);

        // then
        Asserts.assertEquals(node.name, "n9");
    }

    @Test
    public void concurrentUnmarshalTest() throws Exception {
        // given
        ExecutorService executorService = Executors.newFixedThreadPool(8);
        List<Future<Node>> futures = new ArrayList<>();
        EzyObject data = newNodes(MAX_DEPTH - 1);

        // when
        try {
            for (int i = 0; i < 32; ++i) {
                futures.add(executorService.submit(() -> unmarshaller.unmarshal(data, Node.class)));
            }

            // then
            for (Future<Node> future : futures) {
                Asserts.assertEquals(future.get().name, "n" + (MAX_DEPTH - 2));
            }
        } finally {
            executorService.shutdown();
        }
    }

    @Test
    public void customMaxDepthTest() {
        // given
        EzySimpleUnmarshaller limited = new EzySimpleUnmarshaller(3);
        EzySimpleUnmarshaller enough = new EzySimpleUnmarshaller(4);
        EzyArray inner = EzyEntityFactory.newArray();
        inner.add(1, 2);
        EzyArray middle = EzyEntityFactory.newArray();
        middle.add(inner);
        EzyArray outer = EzyEntityFactory.newArray();
        outer.add(middle);

        // when
        Throwable e = Asserts.assertThrows(() -> limited.unmarshal(outer, Integer[][][].class));
        Integer[][][] actual = enough.unmarshal(outer, Integer[][][].class);

        // then
        Asserts.assertEqualsType(e, EzyUnmarshalDepthException.class);
        Asserts.assertEquals(actual[0][0][1], 2);
    }

    @Test
    public void nonPositiveMaxDepthUsesDefaultTest() {
        // given
        EzySimpleUnmarshaller zero = new EzySimpleUnmarshaller(0);
        EzySimpleUnmarshaller negative = new EzySimpleUnmarshaller(-1);

        // when
        int zeroMaxDepth = FieldUtil.getFieldValue(zero, "maxDepth");
        int negativeMaxDepth = FieldUtil.getFieldValue(negative, "maxDepth");
        int defaultMaxDepth = FieldUtil.getFieldValue(new EzySimpleUnmarshaller(), "maxDepth");

        // then
        Asserts.assertEquals(zeroMaxDepth, MAX_DEPTH);
        Asserts.assertEquals(negativeMaxDepth, MAX_DEPTH);
        Asserts.assertEquals(defaultMaxDepth, MAX_DEPTH);
    }

    @Test
    public void wrongTypeAtBottomIsReportedWithoutDumpingValueTest() throws Exception {
        // given
        EzyObject data = newNodes(MAX_DEPTH - 10);
        EzyObject bottom = data;
        while (bottom.containsKey("child")) {
            bottom = bottom.get("child");
        }
        bottom.put("child", "not a node");

        // when
        long startTime = System.currentTimeMillis();
        Throwable e = runOnSmallStack(() -> unmarshaller.unmarshal(data, Node.class));
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Asserts.assertEqualsType(e, EzyReadValueException.class);
        Assert.assertTrue(e.getMessage().length() < 300, e.getMessage());
        Assert.assertTrue(elapsedTime < 1000, "took: " + elapsedTime + " ms");
    }

    private static Throwable runOnSmallStack(Callable<?> task) throws Exception {
        Throwable[] result = new Throwable[1];
        Thread thread = new Thread(null, () -> {
            try {
                task.call();
            } catch (Throwable e) {
                result[0] = e;
            }
        }, "small-stack", SMALL_STACK_SIZE);
        thread.start();
        thread.join();
        return result[0];
    }

    private static EzyObject newNodes(int depth) {
        EzyObject value = null;
        for (int i = 0; i < depth; ++i) {
            EzyObject object = EzyEntityFactory.newObject();
            object.put("name", "n" + i);
            if (value != null) {
                object.put("child", value);
            }
            value = object;
        }
        return value;
    }

    private static EzyObject newTreeNodes(int depth) {
        EzyObject value = null;
        for (int i = 0; i < depth; ++i) {
            EzyObject object = EzyEntityFactory.newObject();
            object.put("name", "n" + i);
            EzyArray children = EzyEntityFactory.newArray();
            if (value != null) {
                children.add(value);
            }
            object.put("children", children);
            value = object;
        }
        return value;
    }

    @Test
    public void sessionContainsUnwrapperTest() {
        EzySimpleUnmarshaller simpleUnmarshaller = new EzySimpleUnmarshaller();
        simpleUnmarshaller.addUnwrapper(Node.class, (u, input, output) -> {});
        simpleUnmarshaller.addReader(
            UnwrapperCheck.class,
            (u, value) -> new UnwrapperCheck(
                u.containsUnwrapper(Node.class),
                u.containsUnwrapper(TreeNode.class)
            )
        );

        UnwrapperCheck check = simpleUnmarshaller.unmarshal("check", UnwrapperCheck.class);

        Asserts.assertTrue(check.containsNodeUnwrapper);
        Asserts.assertFalse(check.containsTreeNodeUnwrapper);
    }

    @EzyObjectBinding
    public static class Node {
        public String name;
        public Node child;
    }

    @EzyObjectBinding
    public static class TreeNode {
        public String name;
        public List<TreeNode> children;
    }

    public static class UnwrapperCheck {
        public final boolean containsNodeUnwrapper;
        public final boolean containsTreeNodeUnwrapper;

        public UnwrapperCheck(
            boolean containsNodeUnwrapper,
            boolean containsTreeNodeUnwrapper
        ) {
            this.containsNodeUnwrapper = containsNodeUnwrapper;
            this.containsTreeNodeUnwrapper = containsTreeNodeUnwrapper;
        }
    }
}
