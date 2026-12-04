% Town planner logic agent (situation calculus), SWI-Prolog.
%
% A situation is s0 or result(Action, Situation). The actions are
%   reqf, reqm, reqe   request one unit of food, materials or energy
%   b1, b2             construct building 1 or building 2
% kb.pl gives the resources in s0 and what each building consumes.
%
% Query:  ?- goal(S).   S is a situation in which both buildings are built.
%
% The code below is the 2023 submission. Only comments were added in 2026.

:-
    include('kb.pl').

% goal(S): S is a situation in which b1 and b2 have each been done once.
% With S unbound it searches for the shortest such situation.

goal(S) :-
    ids(S, 1).

% ids(S, L): iterative deepening, starting from depth limit L.
% req/6 recurses on the previous situation before it checks anything, so a
% plain depth-first proof of goal2(S) with S unbound never returns. The depth
% limit cuts every branch off, and the limit grows by one until a proof fits.
% call_with_depth_limit/3 binds R to the depth reached on success and to
% depth_limit_exceeded if the limit was hit. If the proof fails without
% hitting the limit, both branches fail, so a ground query that is false
% comes back false instead of looping.
ids(S, L) :-
    (call_with_depth_limit(goal2(S), L,R), number(R));
    (call_with_depth_limit(goal2(S),L,R), R=depth_limit_exceeded,L1 is L+1, ids(S, L1)).

% goal2(S): the goal test. The last two arguments of req/6 count how often
% b1 and b2 were done; each must be exactly 1. The resource levels are free.
goal2(S) :-
    req(_, _, _, S,1, 1).

% req(Food, Materials, Energy, Situation, Build1, Build2):
% in Situation the town holds Food, Materials and Energy, and b1 and b2 have
% been done Build1 and Build2 times. One clause for s0 and one successor-state
% clause per action. Each successor clause first solves req/6 for the previous
% situation and then applies the effect of its action.

% Initial situation: resources from kb.pl, nothing built.
% (Build1 and Build2 are unused here, so SWI-Prolog prints a singleton
% warning when the file is loaded. It is harmless.)
req(CurrentFood, CurrentMaterial, CurrentEnergy, Output,0, 0) :-
    Build1 = 0,
    Build2 = 0,
    Output = s0,
    food(CurrentFood),
    materials(CurrentMaterial),
    energy(CurrentEnergy).

% Requests: one more unit of one resource, the rest unchanged.
req(CurrentFood, CurrentMaterial, CurrentEnergy, result(reqf, RecursiveOutput), Build1, Build2) :-
    req(OldCurrentFood, CurrentMaterial, CurrentEnergy, RecursiveOutput, Build1, Build2),
    CurrentFood  is OldCurrentFood + 1.

req(CurrentFood, CurrentMaterial, CurrentEnergy, result(reqm, RecursiveOutput), Build1, Build2) :-
    req(CurrentFood, OldCurrentMaterial, CurrentEnergy, RecursiveOutput, Build1, Build2),
    CurrentMaterial is OldCurrentMaterial + 1.

req(CurrentFood, CurrentMaterial, CurrentEnergy, result(reqe, RecursiveOutput) , Build1, Build2) :-
    req(CurrentFood, CurrentMaterial, OldCurrentEnergy, RecursiveOutput, Build1, Build2),
    CurrentEnergy is OldCurrentEnergy + 1.

% Builds: the build counter goes up by one and the building's needs are
% subtracted. The build is only possible if no resource goes below zero.
req(CurrentFood, CurrentMaterial, CurrentEnergy, result(b1, RecursiveOutput), Build1, Build2) :-
    req(OldFood, OldMaterial, OldEnergy, RecursiveOutput, OldBuild1, Build2),
    Build1 is OldBuild1 + 1,
    build1(NeededFood, NeededMaterial, NeededEnergy),
    CurrentFood is OldFood - NeededFood,
    CurrentMaterial is OldMaterial - NeededMaterial,
    CurrentEnergy is OldEnergy - NeededEnergy,
    CurrentFood >= 0,
    CurrentMaterial >= 0,
    CurrentEnergy >= 0.

req(CurrentFood, CurrentMaterial, CurrentEnergy, result(b2, RecursiveOutput), Build1, Build2) :-
    req(OldFood, OldMaterial, OldEnergy, RecursiveOutput, Build1, OldBuild2),
    Build2 is OldBuild2 + 1,
    build2(NeededFood, NeededMaterial, NeededEnergy),
    CurrentFood is OldFood - NeededFood,
    CurrentMaterial is OldMaterial - NeededMaterial,
    CurrentEnergy is OldEnergy - NeededEnergy,
    CurrentFood >= 0,
    CurrentMaterial >= 0,
    CurrentEnergy >= 0.
    
