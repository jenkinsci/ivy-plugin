# Ivy Plugin

Provides Jenkins integration with [Apache Ivy](http://ant.apache.org/ivy/).

This plugin automatically configures a build to trigger other builds
based on dependency configuration via [Apache Ivy](http://ant.apache.org/ivy).

## Supported versions

The [release notes](https://plugins.jenkins.io/ivy/releases/) include entries when the version of Apache Ivy is changed in the plugin.

Here is a partial list of Apache Ivy versions and their matching inclusion in the Ivy plugin:

| Apache Ivy version | First plugin release to include it |
| ------------------ | ---------------------------------- |
| 2.6.0              | [`609.v66779e68503d`](https://github.com/jenkinsci/ivy-plugin/releases/tag/609.v66779e68503d) |
| 2.5.3              | [`2.8`](https://github.com/jenkinsci/ivy-plugin/releases/tag/ivy-2.8) |
| 2.5.2              | [`2.6`](https://github.com/jenkinsci/ivy-plugin/releases/tag/ivy-2.6) |
| 2.5.1              | [`2.3`](https://github.com/jenkinsci/ivy-plugin/releases/tag/ivy-2.3) |
| 2.5.0              | [`2.2`](https://github.com/jenkinsci/ivy-plugin/releases/tag/ivy-2.2) |

## Creating an Ivy Project (added in version 1.0)

By using an Ivy project instead of a Freestyle project Jenkins can
simplify the job configuration. It will auto-detect all the ivy modules
you checked out, create builds for them, and automatically generate the
upstream/downstream build triggers based on your Ivy dependencies.

1.  Click on the "New Job" link
    ![](docs/images/new-job.png)
2.  Enter a project name and choose "Build an Ivy project"
    ![](docs/images/new-ivy-project.png)
3.  Fill in your SCM details (you can choose to check out a single ivy
    module, or an entire branch of ivy modules)
4.  Choose the Ant version to build with and enter the targets you want
    run. Most of the options have sensible defaults so you only need to
    fill them in if your modules are set up differently than the default
    values expect. If you want to build each module as a separate job,
    expand the "Advanced" section and check "Build modules as separate
    jobs". If you are polling for changes from your SCM, you can also
    optionally choose to only build changed modules.
    ![](docs/images/ivy-project-configuration.png)
5.  Now on your Jenkins job page you will see a "Modules" link
    ![](docs/images/modules.png)
6.  This will give you a view of all the discovered ivy modules you
    checked out (Note: you will need to build the project once before
    the modules show up)
    ![](docs/images/modules-view.png)
7.  The upstream/downstream project build triggers will be automatically
    generated from the dependencies in your ivy files.
    ![](docs/images/upstream-downstream.png)
8.  If you chose to build the modules as separate jobs, then you can
    click on a module in the module view to see all the individual
    builds, SCM changes, artifacts, etc.
9.  If you want to run different targets on a certain module then you
    can override the default targets in the module configuration.
    ![](docs/images/ivy-module-configuration.png)

## Build Trigger Configuration (for Freestyle Projects)

![](docs/images/hudson_ivy_build_trigger.png)

Add the **Trigger the build of other projects based on the Ivy dependency
management system** post-build action to each Freestyle job that declares or
produces an Ivy module. Set the descriptor path relative to the workspace and
run each job once so Jenkins can read its descriptor. The project page shows
the upstream and downstream jobs discovered from these descriptors.

![](docs/images/hudson_ivy_-_project_associations.png)

### Troubleshooting missing upstream jobs

The warning `no matching versions` means Jenkins found jobs for a module
but none matched that dependency. Ivy can still resolve the dependency
during the build.

1. Check that the upstream job is enabled and has run with the post-build
   action configured. Its `<info organisation="example" module="lib">`
   matches a dependency with `org="example"` and `name="lib"`.
2. Check **Ivy Revision Matching** in the Jenkins global configuration.
   By default, all jobs with the same organisation and module name can
   match, even across branches. With this option enabled, branches must
   match and the dependency must use a dynamic revision. For example,
   `1.+` matches a job producing `1.0`, but a fixed `1.0` does not.
3. If the build uses custom Ivy settings, register the `ivysettings.xml`
   file in the Jenkins global configuration and select it in the post-build
   action. Otherwise the action uses Ivy's bundled settings. Specify an
   Ivy properties file on the job if needed.
