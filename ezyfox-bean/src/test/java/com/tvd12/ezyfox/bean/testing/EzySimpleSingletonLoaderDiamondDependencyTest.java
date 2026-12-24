package com.tvd12.ezyfox.bean.testing;

import com.tvd12.ezyfox.bean.EzyBeanContext;
import com.tvd12.ezyfox.bean.annotation.EzyAutoBind;
import com.tvd12.ezyfox.bean.impl.EzySimpleBeanContext;
import org.testng.annotations.Test;

public class EzySimpleSingletonLoaderDiamondDependencyTest {

    @Test
    public void loadSharedDependencyTwiceWithoutCircularTest() {
        EzyBeanContext context = EzySimpleBeanContext.builder()
            .addSingletonClasses(
                Root.class,
                Left.class,
                Right.class,
                Shared.class
            )
            .build();

        Root root = context.getSingleton(Root.class);

        assert root != null;
        assert root.left.shared == root.right.shared;
        assert root.left.shared == context.getSingleton(Shared.class);
    }

    public static class Root {
        public final Left left;
        public final Right right;

        @EzyAutoBind
        public Root(Left left, Right right) {
            this.left = left;
            this.right = right;
        }
    }

    public static class Left {
        public final Shared shared;

        @EzyAutoBind
        public Left(Shared shared) {
            this.shared = shared;
        }
    }

    public static class Right {
        public final Shared shared;

        @EzyAutoBind
        public Right(Shared shared) {
            this.shared = shared;
        }
    }

    public static class Shared {}
}
