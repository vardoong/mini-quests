def esc: gsub("&"; "&amp;") | gsub("<"; "&lt;") | gsub(">"; "&gt;");

(env.COMMIT_MESSAGE // "정보 없음"
| split("\n")[0]
| .[0:200]
| esc) as $commit
| "\(env.TITLE) \(env.REPO)" as $title
| "\(env.RUN_NAME) #\(env.RUN_NUMBER)" as $workflow
| {
    text: ($title | esc),
    blocks: [
        {
            type: "markdown",
            text: "# \($title | esc)\n\n**Workflow:** \($workflow | esc)\n\n**Branch:** \(env.BRANCH | esc)\n\n**Actor:** \(env.ACTOR | esc)\n\n**Commit message:** \($commit)\n\n [Github Actions](\(env.RUN_URL))"
        },
        {type: "divider"}
    ]
  }
