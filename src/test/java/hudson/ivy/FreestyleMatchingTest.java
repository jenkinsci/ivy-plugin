package hudson.ivy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleProject;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.ivy.Ivy;
import org.apache.ivy.core.resolve.ResolveOptions;
import org.apache.ivy.core.settings.IvySettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.SingleFileSCM;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class FreestyleMatchingTest {
    @TempDir
    Path tempDir;

    @Test
    void resolvedFixedVersionCanStillBeExcludedFromJenkinsGraph(JenkinsRule j) throws Exception {
        String libraryXml = module("lib", """
                <publications/>
                """);
        String consumerXml = consumer("fixed", "1.0");
        Path settingsFile = localIvySettings(libraryXml);
        Path standaloneDescriptor = Files.writeString(tempDir.resolve("ivy.xml"), consumerXml);

        IvySettings ivySettings = new IvySettings();
        ivySettings.setDefaultCache(tempDir.resolve("cache").toFile());
        Ivy ivy = Ivy.newInstance(ivySettings);
        ivy.configure(settingsFile.toFile());
        var report = ivy.resolve(standaloneDescriptor.toUri().toURL(), new ResolveOptions().setDownload(false));
        assertFalse(report.hasError(), report.getAllProblemMessages().toString());
        assertEquals(1, report.getDependencies().size());
        assertEquals("1.0", report.getDependencies().get(0).getResolvedId().getRevision());

        var triggerSettings = j.jenkins.getDescriptorByType(IvyBuildTrigger.DescriptorImpl.class);
        triggerSettings.setConfigurations(new IvyBuildTrigger.IvyConfiguration[] {
            new IvyBuildTrigger.IvyConfiguration("local", settingsFile.toString())
        });
        triggerSettings.setExtendedVersionMatching(true);

        var library = freestyle(j, "lib", libraryXml, "local");
        var fixed = freestyle(j, "fixed", consumerXml, "local");
        var dynamic = freestyle(j, "dynamic", consumer("dynamic", "1.+"), "local");
        var unmatched = freestyle(j, "unmatched", consumer("unmatched", "2.+"), "local");
        j.waitUntilNoActivity();

        assertFalse(fixed.getUpstreamProjects().contains(library));
        assertTrue(dynamic.getUpstreamProjects().contains(library));
        assertFalse(unmatched.getUpstreamProjects().contains(library));
        j.buildAndAssertSuccess(library);
        j.waitUntilNoActivity();
        assertEquals(1, fixed.getLastBuild().getNumber());
        assertEquals(2, dynamic.getLastBuild().getNumber());
        assertEquals(1, unmatched.getLastBuild().getNumber());

        triggerSettings.setExtendedVersionMatching(false);
        j.jenkins.rebuildDependencyGraph();
        assertTrue(fixed.getUpstreamProjects().contains(library));
        assertTrue(unmatched.getUpstreamProjects().contains(library));
        j.buildAndAssertSuccess(library);
        j.waitUntilNoActivity();
        assertEquals(2, fixed.getLastBuild().getNumber());
    }

    private Path localIvySettings(String libraryXml) throws Exception {
        Path publishedLibrary = Files.createDirectories(tempDir.resolve("repository/lib/1.0"));
        Files.writeString(publishedLibrary.resolve("ivy.xml"), libraryXml);
        return Files.writeString(tempDir.resolve("ivysettings.xml"), """
                <ivysettings>
                    <settings defaultResolver="local"/>
                    <resolvers>
                        <filesystem name="local">
                            <ivy pattern="${ivy.settings.dir}/repository/[module]/[revision]/ivy.xml"/>
                            <artifact pattern="${ivy.settings.dir}/repository/[module]/[revision]/[artifact].[ext]"/>
                        </filesystem>
                    </resolvers>
                </ivysettings>
                """);
    }

    private FreeStyleProject freestyle(JenkinsRule j, String name, String descriptor, String settings)
            throws Exception {
        var job = j.createFreeStyleProject(name);
        job.setScm(new SingleFileSCM("ivy.xml", descriptor));
        job.getPublishersList().add(new IvyBuildTrigger("ivy.xml", settings, null, false, false));
        j.buildAndAssertSuccess(job);
        return job;
    }

    private static String consumer(String name, String revision) {
        return module(name, """
                <dependencies>
                    <dependency org="example" name="lib" rev="%s"/>
                </dependencies>
                """.formatted(revision));
    }

    private static String module(String name, String content) {
        return """
                <ivy-module version="2.0">
                    <info organisation="example" module="%s" revision="1.0"/>
                    %s
                </ivy-module>
                """.formatted(name, content);
    }
}
