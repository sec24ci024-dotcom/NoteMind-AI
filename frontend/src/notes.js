// Local examples for checking the layout. No PDF or API requests.
export const notes = [
  {
    file: "Java Notes.pdf", page: 2, title: "Objects and inheritance",
    question: "How does overriding work?", heading: "Method overriding",
    answer: "A subclass can provide its own version of an inherited method. Java selects the implementation at runtime based on the actual object.",
    before: "StudentPlan extends Plan and overrides price(). A Plan variable can refer to a StudentPlan.",
    quote: "Java uses the actual object to select the overridden method at runtime.",
    after: "The parent constructor sets the fee to 1000. The override subtracts 200 and returns 800.",
    code: true
  },
  {
    file: "Smart Solar.pdf", page: 4, title: "Water for wildlife",
    question: "Why use solar power here?", heading: "Water in remote areas",
    answer: "A solar-powered station can keep water available to wildlife in dry areas with fewer visits from people.",
    before: "Water sources can dry up in remote forests.",
    quote: "The solar-powered station monitors water levels and refills the tank automatically.",
    after: "This reduces the need for people to visit the station to check the tank."
  },
  {
    file: "Networks.pdf", page: 1, title: "Network addresses",
    question: "What does DNS do?", heading: "Finding a server",
    answer: "DNS helps your browser find the IP address associated with a domain name.",
    before: "People usually remember website names more easily than numeric addresses.",
    quote: "DNS can map a domain name to an IP address.",
    after: "The browser uses that address to connect to the server."
  }
]
