# Running the tests inside a cloud session

Found out during 0.162.2: Google's own download host is allowed there, so one test class runs in 5 to 60 seconds without
waiting for GitHub. The engine isn't in it and nothing is signed: **conformance and signing stay on GitHub Actions**, and only
their green run counts.

Everything goes in the session's scratchpad (`$S`), never in the repository; a new container starts from nothing.

1. **Android's tools.** Take the newest `commandlinetools-linux-…_latest.zip` named in
   `https://dl.google.com/android/repository/repository2-3.xml`, unpack it as `$S/sdk/cmdline-tools/latest`, set
   `ANDROID_HOME=$S/sdk`, accept the licences, then
   `sdkmanager 'platforms;android-37.0' 'build-tools;36.0.0' 'platform-tools'`.
2. **The workspace.** Clone this repository as `$S/ws/Video`, then from `$S`:
   - `python3 ws/Video/.github/build/prepare-supernova159-workspace.py --root ws` (fetches MediaLib and FileCore as pinned)
   - `python3 ws/Video/.github/build/fetch-pretend-android.py`
   - `python3 ws/Video/.github/build/build-supernova146-jetty.py --workspace ws/Video/build/supernova146-jetty`
3. **Maven Central answers "429, too many requests"** from there. An init script (`gradlew -I mirror.gradle`) that turns the
   address of `repo.maven.apache.org` and `repo1.maven.org` into
   `https://maven-central.storage-download.googleapis.com/maven2` cures it. Jetty's inputs can be fetched from the same mirror
   first, into `build/supernova146-jetty/inputs`, by the names and SHA-256 in `jetty-supernova146.lock.json`.
4. **Run,** in `$S/ws/Video`, with the whole class name (a `*` in it is very slow):

   ```
   ./gradlew testNoamazonReleaseUnitTest --tests 'app.or.archos.package.TheTest' -I $S/mirror.gradle \
     -PfoundationVerify -PsupernovaQa -Puniversal -Parm64only --no-configuration-cache \
     -x :FileCoreLibrary:ndkBuild -x :MediaLib:ndkBuild
   ```

   The libraries' own tests are `:MediaLib:testReleaseUnitTest` and `:FileCoreLibrary:testReleaseUnitTest`. Copy what changed
   from the repository into `ws/Video` first, all but `AndroidManifest.xml` and `res/xml/searchable_video.xml`, which step 2
   prepared there.

`WebdavIpv6AuthTest` fails there for want of IPv6; it passes on GitHub.
