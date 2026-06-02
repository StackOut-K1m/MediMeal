$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "C:\SSAFY\sts-5.0.1.RELEASE\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_25.0.1.v20251108-1451\jre"
$env:Path = "$env:JAVA_HOME\bin;C:\Users\SSAFY\.m2\wrapper\dists\apache-maven-3.9.15\0226a00282e400185496f3b60ec5a3f029cbdc6893912937d4876d57695224e1\bin;$env:Path"

mvn spring-boot:run
