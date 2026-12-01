def esc: gsub("&"; "&amp;") | gsub("<"; "&lt;") | gsub(">"; "&gt;");

(env.COMMIT_MESSAGE // "정보 없음"
| split("\n")[0]
| .[0:200]
| esc) as $commit
| "\(env.TITLE) \(env.REPO)" as $title
| "\(env.RUN_NAME) #\(env.RUN_NUMBER)" as $workflow
| (if env.CONCLUSION == "success" then "#2eb886"
   elif env.CONCLUSION == "timed_out" then "#e01e5a"
   else "#e01e5a"
   end) as $color
| {
    attachments: [
        {
            color: $color,
            fallback: ($title | esc),
            blocks: [
                {
                    type: "section",
                    text: { type: "mrkdwn", text: "*\($title | esc)*" }
                },
                {
                    type: "section",
                    expand: true,
                    text: {
                        type: "mrkdwn",
                        text: "*Workflow:* \($workflow | esc)\n*Branch:* \(env.BRANCH | esc)\n*Actor:* \(env.ACTOR | esc)\n*Commit message:* \($commit)\n*Duration:* \($duration)\n<\(env.RUN_URL)|GitHub Actions>"
                    }
                }
            ]
        }
    ]
  }