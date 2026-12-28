package v.akfz.dbg.test;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.bundling.Jar;

public class FakeForgePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply("java-library");

        project.getTasks().register("jar", Jar.class);
        project.getTasks().register("runClient");
        project.getTasks().register("runServer");
    }
}