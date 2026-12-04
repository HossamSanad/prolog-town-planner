# AI Project 1 Report

> Report of the 2023 search-agent project. Converted from the original Word document to Markdown in 2026. The wording is unchanged. It describes the original 2023 implementation. The code in `search-agent/` is the 2026 re-implementation.

## A brief discussion about the problem

The problem we encounter is how to create a search agent that is entrusted with organizing a strategy plan for a town that wants to reach a prosperity level of 100. The construction of new buildings, each needing particular resources like food, materials, and energy, is closely related to the town's prosperity. The agent has a predetermined budget of $100,000 that it works within, taking into account the expenses of each action it does. The town can store up to 50 units of each resource, but these units are depleted with each activity, thus resource management is crucial. The agent might ask for expensive delivery in order to gain additional resources.

The development of buildings, each of which adds differently to the level of total prosperity, directly affects the prosperity of the town. Using a set of behaviors that include resource acquisition, consumption, and adding buildings to the town, the agent must identify the best sequence of actions to maximize prosperity while adhering to financial limitations. The task is to investigate many iterations of the plan in order to identify the best strategy for effectively raising the town's prosperity level to 100 while managing the complexities of cost, resource constraints, and building contributions.

Comparing different search strategies adds a more detailed look at how well the agent works for this specific problem. The key to making the search agent successful is finding a good balance between what the town needs right now and its long-term goal of reaching a prosperity level of 100. The project suggests trying out various search methods like basic ones such as BFS and DFS as well as more advanced ones that uses multiple heuristics and decisions to solve the problem like A\* Search and Greedy Search. To see which strategy is the best, we look at factors like how fast it runs, how much computer memory it uses, and how efficiently it works based on the number of steps it takes.

## A discussion the search-tree node ADT implementation

We use the Node class as a basic organizational element in our system for solving problems. It captures important characteristics corresponding to a certain stage of our implementation. The “State” attribute in this class represents where we are right now in terms of prosperity, food, materials, energy, money spent and remaining time in the delay for each request and the waiting time. “Action” attribute indicates the action we are taking whether we request a certain resource or do a build, the “Parent” attribute is the of Node type as well indicating the node we came from, the “Depth” attribute is the extent of our research and how far did we go, and the “PathCost” is the total amount of money we have spent so far.

When the class is instantiated, it needs certain values for these properties to make sure every node fully captures a distinct state in our domain of interest. Having getter and setter methods creates an organized way to access and change the data that is encapsulated, which makes our codebase more readable and modular.

To put it simply, the Node class is a clearly defined container that makes it easier to navigate our problem-solving process in an efficient and well-organized manner, as it plays a crucial role in the formation of our search tree.

## A discussion of the search problem ADT implementation

Representing a generic search problem where an initial state and a set of operators (actions) are used to explore and find a solution. The **generalSearch** method employs different search strategies such as Breadth-First Search, Depth-First Search, Uniform Cost Search, Greedy Search, and A\* Search. These strategies are implemented in separate functions, each handling the specific logic for enqueuing nodes in the search space. The **expand** method generates child nodes by applying available actions to the current state. The code is structured to work with different search algorithms, offering flexibility in solving diverse problems. Additionally, a set (**expandedStates**) is utilized to avoid revisiting the same state during the search process. Overall, this implementation encapsulates the fundamental components of a search problem, allowing for the application of various search strategies to find a solution.

## A discussion of the LLAP problem implementation

Inside the LLAP class, the "**solve**" function serves as the orchestrator of the entire problem-solving process. It begins by parsing the initial state of the town, provided as a string, into a specialized problem instance (LLAPSearch) this function of parsing is responsible for transforming a string representation of the initial state of the town into a structured and usable form for the problem-solving process. It utilizes string parsing techniques to extract relevant parameters such as the initial prosperity level, resource levels (food, materials, energy), unit prices for resources, delivery details, and specifications for building constructions. These extracted parameters are then utilized to create an initial state object and a set of operators (actions) that define the possible moves in the town. The goal test is then set to determine when the town achieves a prosperity level of 100. The function initiates a general search using a specified strategy (e.g., breadth-first, depth-first) to find a solution node that satisfies the goal test.

If a solution is found, the function generates a plan result by traversing from the goal node back to the initial state, extracting all the actions taken and calculating the associated monetary cost, this is done using the “GeneratePlan” function inside the “solve”, this function facilitates the analysis and understanding of the sequence of actions that lead to the successful achievement of the town's prosperity goal. Additionally, the number of nodes expanded during the search process is recorded, these nodes are put into “expandedStates” hashset of type states using a specified getter function for this attribute inside the parent, General Search class.

The final output is a formatted string that includes the plan of actions, monetary cost, and the number of nodes expanded. If no solution is found, the function returns "NOSOLUTION." This function encapsulates the coordination of the problem-solving steps, from initializing the problem to obtaining and presenting the final solution or indicating its absence.

## A description of the main functions implemented

### applyAction(State oldState, Action A)

The `applyAction` function in the `Action` class is a crucial component of the project as it defines how each action affects the state of the town during the problem-solving process. This function takes two parameters: the old state of the town before the action is applied (`oldState`) and the action to be executed (`A`). It calculates and returns the new state of the town after applying the specified action.

The function handles various types of actions, including resource requests (`REQUESTFOOD`, `REQUESTMATERIALS`, `REQUESTENERGY`), waiting (`WAIT`), and building constructions (`BUILD1`, `BUILD2`). For resource requests, it checks if the town is waiting for a delivery. If so, it processes the delivery when the waiting time is completed, updating the resource levels and monetary cost accordingly. If not waiting, it initiates a new request, deducting the required resources and updating the waiting status and time left.

For the `WAIT` action, it simulates the passage of time by decrementing resource levels. If the town is waiting for a delivery, it also processes the delivery when the waiting time is complete. For building constructions, it checks if the town is waiting for a resource delivery. If so, it processes the delivery, updating the resource levels, prosperity, and monetary cost. If not waiting, it initiates the construction, deducting the required resources and updating prosperity and monetary cost.

This function is crucial as it encapsulates the rules governing the impact of each action on the town's state. It ensures that actions are applied consistently, checking for validity and updating the state appropriately. This function is integral to the overall functioning of the search algorithm, guiding the agent in making decisions that lead the town towards the goal of reaching a prosperity level of 100 within the given constraints.

### generateOperators(..)

This function is responsible for creating a list of possible actions (operators) that the agent can take in the town. It takes various parameters that define the characteristics of these actions, such as the amount and delay for resource requests, unit prices for resources, and parameters for building constructions (BUILD1 and BUILD2).

The generated list includes actions like requesting food, materials, and energy, waiting (**WAIT**), and building constructions (**BUILD1** and **BUILD2**), each with specific attributes that influence the town's state.

### parseInitialState function

This function parses the initial state of the town from a provided string, extracting parameters such as initial prosperity, resource levels (food, materials, energy), unit prices for resources, delivery details, and building construction parameters.

It then uses the extracted information to instantiate an initial state object and generate a list of operators by calling the **generateOperators** function. The generated list of operators represents the set of actions the agent can take in the town.

*Note on the correlation between functions 2&3:*

The **parseInitialState** function extracts various parameters from this string, such as initial prosperity, resource levels, unit prices, delivery details, and building construction parameters. These extracted values serve as the parameters for the **generateOperators** function.

The **generateOperators** function then uses these parameters to create a list of operators (actions) that the agent can take within the town. These operators are instances of the **Action** class, and they encapsulate the characteristics of actions like requesting food, materials, and energy, waiting, and building constructions.

Ultimately, the **parseInitialState** function sets up the initial state of the problem by creating an instance of the **LLAPSearch** class (the main problem class) and providing it with the initial state and the list of operators. This correlation between **parseInitialState** and **generateOperators** allows the agent to explore and formulate plans based on the defined action space.

### generalSearch(Problem problem, String queueingFunction)

This function plays the role of an instructor in our implementation where it uses a plan to search through different possibilities and find the best solution. First, it starts with an initial idea of where to look, called the initial state. Then, it follows a plan, checking different paths or actions and recording what it finds.

While doing this, it keeps track of what it has already checked to avoid going in circles (repeated states). If it finds a solution to the puzzle (the goal state), it stops and record the solution it found. The way it looks for solutions can vary – it might check everything in a systematic way (**BFS**), or it might explore one path deeply before moving on to another (**DFS**). There are other strategies like considering the cost of actions (**UCS**) or using heuristics to guess which paths are more promising (**GR1**, **GR2**, **AS1**, **AS2**).

If it's using a strategy like trying a bit of everything and then going deeper if needed (**ID**), it has a special plan for that too. The search continues until it either finds a solution or exhausts all possibilities, indicating that there might not be a solution at all.

## A discussion of how you the various search algorithms were implemented

- Breadth-first Search Strategy: adds each node to the end of the queue.
- Depth-First Search Strategy: adds nodes to the beginning of the list and then enqueues them.
- Iterative Deepening Search Strategy: this addresses the limitations of both DFS and BFS. It starts with the initialization of the depth variable at zero and enters an infinite loop. During each iteration, the function calls **depthLimitedSearch** with the current depth limit. Inside the **depthLimitedSearch**, exploration is limited to a specific depth, and if a solution node is found within this limit, it is returned. The function checks the outcome of the depth-limited search, and if a solution is detected, the corresponding node is returned, indicating the discovery of a solution. If no solution is found within the current depth limit, the depth variable is incremented, and the loop repeats. This iterative process continues, gradually increasing the depth limit. The iterative deepening approach ensures completeness in exploration similar to BFS while addressing memory constraints associated with storing an entire search tree, a characteristic of BFS. This hybrid strategy balances computational efficiency and memory usage, proving advantageous when searching for optimal solutions within resource constraints.
- Uniform Cost Search Strategy: Nodes are inserted into a queue according to their path cost, ensuring that nodes with lesser path costs receive priority in exploration., aiming to minimize the overall cost required to reach the goal.
- A\* Search Strategy: nodes are initially added to the queue. Then, a list called **nodeList** is created from the queue's elements. This list is sorted based on a comparator that considers the sum of a heuristic value and the accumulated cost of each node. The heuristic values (**x1h** and **x2h**) are determined by a specified heuristic function and the prosperity of the states associated with the nodes.

  This comparison ensures that nodes are prioritized in the queue based on the combined cost, which includes both the path cost from the initial state and the heuristic estimate. The goal is to explore nodes that strike a balance between the cost incurred so far and the estimated cost to reach the goal, aligning with the A\* Search strategy.

  After sorting, the original queue is cleared, and the sorted nodes from **nodeList** are added back to the queue. This process organizes the nodes in the queue according to their combined cost, optimizing the exploration of nodes likely to contribute to an efficient path to the goal.

- Greedy Search Strategy: the GS algorithm with heuristic functions one and two prioritizes node expansion based on estimations of the remaining cost to reach the goal, incorporating factors such as resource consumption, unit prices, and prosperity effects. The choice between **heuristicone** and **heuristictwo** is determined by the specified heuristic number (**num**). This approach aims to efficiently guide the search toward solutions that are expected to lead to the goal more rapidly, according to the provided heuristics.

## A discussion of the heuristic functions in the case of greedy or A\* and an argument for their admissibility

The provided heuristics, **heuristicone** and **heuristictwo**, are designed to estimate the cost of reaching the goal state from a given state in the search problem. Both heuristics use a combination of factors related to the costs associated with actions and the current level of prosperity. Let's break down each heuristic:

- **Heuristic One:**
  - This heuristic calculates a weighted sum of the minimum costs associated with two building actions (**BUILD1** and **BUILD2**). The costs considered include materials, food, energy, and the overall price of the building.
  - The weighting factor involves the current level of prosperity. As prosperity increases, the factor decreases, suggesting a diminishing impact of prosperity on the cost estimate.
  - The resulting value is an admissible heuristic because it never overestimates the true cost to reach the goal. This is evident as the heuristic considers the minimum costs and incorporates a factor that decreases with increasing prosperity.
- **Heuristic Two:**
  - Similar to Heuristic One, this heuristic also calculates a weighted sum of minimum costs but introduces an additional factor related to the maximum prosperity effect among the two building actions.
  - The new factor in the denominator adjusts the heuristic based on the maximum prosperity effect, considering a more substantial impact on the cost estimate.
  - Like Heuristic One, Heuristic Two is admissible. It considers both the minimum costs and a factor that ensures the estimate remains within bounds. The use of the maximum prosperity effect provides a more nuanced estimation, making the heuristic suitable for guiding the search algorithm.
