package v.akfz.dbg.helper.impl;

import org.gradle.api.Project;
import org.gradle.api.tasks.compile.JavaCompile;
import v.akfz.dbg.helper.api.Helper;
import v.akfz.dbg.helper.api.LoaderContext;

import java.util.List;

/**
 * Adds DBuild dependency and passes required annotation processor arguments.
 */
public class DbuildDepHelper implements Helper {

    @Override public String name() { return "dbuild"; }
    @Override public int order() { return 10; }

    @Override
    public void apply(LoaderContext ctx) {
        List<String> args = ctx.block().getHelperArgs("dbuild");
        if (args.isEmpty()) throw new IllegalStateException("dbuild(version) requires a version");
        String notation = "v.akfz:DBuild:" + args.get(0);

        Project p = ctx.project();
        String loader = ctx.loader();
        String modId = ctx.modId();

        p.getDependencies().add("compileOnly", notation);
        p.getDependencies().add("annotationProcessor", notation);

        p.getTasks().withType(JavaCompile.class).configureEach(task -> {
            task.getOptions().getCompilerArgs().add("-AmodLoaderTarget=" + loader);
            task.getOptions().getCompilerArgs().add("-AmodId=" + modId);
        });

        p.getLogger().lifecycle("[dbuild/{}] + {} (compileOnly, AP) with modLoaderTarget={}, modId={}",
                loader, notation, loader, modId);
    }
}