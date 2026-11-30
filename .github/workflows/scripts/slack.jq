def esc: gsub("&"; "&amp;") | gsub("<"; "&lt;") | gsub(">"; "&gt;");
(env.COMMIT_MESSAGE | split("\n")[0] // "정보 없음" | .[0:200] | esc) as $commit
| "\(env.TITLE) \(env.REPO)" as $title
| [
    {items: [
      {block: {type: "section", text: {type: "mrkdwn", text: "*Workflow*\n\(env.RUN_NAME | esc) #\(env.RUN_NUMBER)"}}}
    ]},
    {items: [
      {block: {type: "section", text: {type: "mrkdwn", text: "*Branch*\n\(env.BRANCH | esc)"}}},
      {block: {type: "section", text: {type: "mrkdwn", text: "*Actor*\n\(env.ACTOR | esc)"}}}
    ]},
    {items: [
      {block: {type: "section", text: {type: "mrkdwn", text: "*Commit message*\n\($commit)"}}}
    ]}
  ] as $rows
| {
    text: ($title | esc),
    blocks: [
      {type: "layout", label: $title[0:150], is_label_visible: true, rows: $rows,
        fallback: ([{type: "section", text: {type: "mrkdwn", text: "*\($title | esc)*"}}] + [$rows[].items[].block])
      },
      {type: "actions", elements: [
        {type: "button", text: {type: "plain_text", text: "실행 결과 보기"}, url: env.RUN_URL}
      ]}
    ]
  }
